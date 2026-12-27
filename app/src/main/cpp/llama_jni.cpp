#include <jni.h>
#include <android/log.h>

#include <atomic>
#include <cstdint>
#include <cstring>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

#include "ggml.h"
#include "llama.h"
#include "mtmd.h"
#include "mtmd-helper.h"

#define SHOUJI_TAG "ShoujiLlama"

namespace {

std::atomic<bool> g_cancel{false};
std::atomic<bool> g_busy{false};
std::once_flag g_init_once;

void log_callback(enum ggml_log_level level, const char * text, void * /*user_data*/) {
    if (level >= GGML_LOG_LEVEL_WARN && text != nullptr) {
        int priority = level >= GGML_LOG_LEVEL_ERROR ? ANDROID_LOG_ERROR : ANDROID_LOG_WARN;
        __android_log_write(priority, SHOUJI_TAG, text);
    }
}

void init_backend_once() {
    std::call_once(g_init_once, [] {
        llama_log_set(log_callback, nullptr);
        mtmd_log_set(log_callback, nullptr);
        llama_backend_init();
    });
}

struct BusyGuard {
    BusyGuard() { g_busy.store(true); }
    ~BusyGuard() { g_busy.store(false); }
};

struct ModelGuard {
    llama_model * p = nullptr;
    ~ModelGuard() { if (p) llama_model_free(p); }
};

struct ContextGuard {
    llama_context * p = nullptr;
    ~ContextGuard() { if (p) llama_free(p); }
};

struct MtmdGuard {
    mtmd_context * p = nullptr;
    ~MtmdGuard() { if (p) mtmd_free(p); }
};

struct ChunksGuard {
    mtmd_input_chunks * p = nullptr;
    ~ChunksGuard() { if (p) mtmd_input_chunks_free(p); }
};

struct SamplerGuard {
    llama_sampler * p = nullptr;
    ~SamplerGuard() { if (p) llama_sampler_free(p); }
};

struct BatchGuard {
    llama_batch batch{};
    bool initialized = false;
    ~BatchGuard() { if (initialized) llama_batch_free(batch); }
};

struct BitmapList {
    std::vector<mtmd_bitmap *> items;
    ~BitmapList() { for (mtmd_bitmap * item : items) mtmd_bitmap_free(item); }
};

bool throw_illegal_state(JNIEnv * env, const char * message) {
    jclass cls = env->FindClass("java/lang/IllegalStateException");
    if (cls != nullptr) {
        env->ThrowNew(cls, message);
        env->DeleteLocalRef(cls);
    }
    return false;
}

std::string read_utf8_bytes(JNIEnv * env, jbyteArray array) {
    std::string out;
    if (array == nullptr) return out;
    const jsize length = env->GetArrayLength(array);
    if (length <= 0) return out;
    out.resize(static_cast<size_t>(length));
    env->GetByteArrayRegion(array, 0, length, reinterpret_cast<jbyte *>(out.data()));
    return out;
}

std::string trim_incomplete_utf8(const std::string & s) {
    const size_t length = s.size();
    if (length == 0) return s;
    size_t start = length - 1;
    while (start > 0 && (static_cast<unsigned char>(s[start]) & 0xC0) == 0x80) --start;
    const unsigned char lead = static_cast<unsigned char>(s[start]);
    size_t needed = 1;
    if ((lead & 0x80) == 0) needed = 1;
    else if ((lead & 0xE0) == 0xC0) needed = 2;
    else if ((lead & 0xF0) == 0xE0) needed = 3;
    else if ((lead & 0xF8) == 0xF0) needed = 4;
    if (length - start < needed) return s.substr(0, start);
    return s;
}

jbyteArray to_byte_array(JNIEnv * env, const std::string & value) {
    jbyteArray out = env->NewByteArray(static_cast<jsize>(value.size()));
    if (out != nullptr && !value.empty()) {
        env->SetByteArrayRegion(out, 0, static_cast<jsize>(value.size()), reinterpret_cast<const jbyte *>(value.data()));
    }
    return out;
}

} // namespace

extern "C" JNIEXPORT jobject JNICALL
Java_com_shouji_notes_data_LocalTitleEngine_nativeGenerate(
    JNIEnv * env,
    jobject /*thiz*/,
    jstring jModelPath,
    jstring jMmprojPath,
    jbyteArray jPromptUtf8,
    jobjectArray jImages,
    jintArray jWidths,
    jintArray jHeights,
    jint threads,
    jint contextTokens,
    jint maxNewTokens,
    jint imageMinTokens,
    jint imageMaxTokens) {

    if (g_busy.exchange(true)) {
        throw_illegal_state(env, "本地模型正在拟题，请稍候");
        return nullptr;
    }
    BusyGuard busy_guard;
    g_cancel.store(false);
    init_backend_once();

    if (jModelPath == nullptr || jMmprojPath == nullptr) {
        throw_illegal_state(env, "模型路径无效");
        return nullptr;
    }
    const char * model_path = env->GetStringUTFChars(jModelPath, nullptr);
    const char * mmproj_path = env->GetStringUTFChars(jMmprojPath, nullptr);
    if (model_path == nullptr || mmproj_path == nullptr) {
        if (model_path) env->ReleaseStringUTFChars(jModelPath, model_path);
        if (mmproj_path) env->ReleaseStringUTFChars(jMmprojPath, mmproj_path);
        throw_illegal_state(env, "模型路径无法读取");
        return nullptr;
    }

    struct PathGuard {
        JNIEnv * env;
        jstring model;
        jstring mmproj;
        const char * model_chars;
        const char * mmproj_chars;
        ~PathGuard() {
            if (model_chars) env->ReleaseStringUTFChars(model, model_chars);
            if (mmproj_chars) env->ReleaseStringUTFChars(mmproj, mmproj_chars);
        }
    } path_guard{env, jModelPath, jMmprojPath, model_path, mmproj_path};

    const int n_threads = threads < 1 ? 1 : (threads > 8 ? 8 : threads);
    const int n_ctx = contextTokens < 1024 ? 1024 : (contextTokens > 8192 ? 8192 : contextTokens);
    const int n_predict = maxNewTokens < 8 ? 8 : (maxNewTokens > 256 ? 256 : maxNewTokens);
    const int img_min = imageMinTokens < 16 ? 16 : imageMinTokens;
    const int img_max = imageMaxTokens < img_min ? img_min : imageMaxTokens;
    const int n_batch = 1024;

    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = 0;
    model_params.load_mode = LLAMA_LOAD_MODE_AUTO;
    model_params.check_tensors = false;
    model_params.use_extra_bufts = true;

    ModelGuard model;
    model.p = llama_model_load_from_file(model_path, model_params);
    if (model.p == nullptr) {
        throw_illegal_state(env, "加载本地模型失败，请确认模型文件完整或重新下载");
        return nullptr;
    }

    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = static_cast<uint32_t>(n_ctx);
    ctx_params.n_batch = static_cast<uint32_t>(n_batch);
    ctx_params.n_ubatch = static_cast<uint32_t>(n_batch);
    ctx_params.n_seq_max = 1;
    ctx_params.n_threads = n_threads;
    ctx_params.n_threads_batch = n_threads;
    ctx_params.flash_attn_type = LLAMA_FLASH_ATTN_TYPE_AUTO;
    ctx_params.offload_kqv = false;
    ctx_params.no_perf = true;
    ctx_params.abort_callback = [](void * /*data*/) -> bool { return g_cancel.load(); };
    ctx_params.abort_callback_data = nullptr;

    ContextGuard lctx;
    lctx.p = llama_init_from_model(model.p, ctx_params);
    if (lctx.p == nullptr) {
        throw_illegal_state(env, "创建本地推理上下文失败（内存可能不够）");
        return nullptr;
    }

    mtmd_context_params vision_params = mtmd_context_params_default();
    vision_params.use_gpu = false;
    vision_params.n_threads = n_threads;
    vision_params.print_timings = false;
    vision_params.media_marker = mtmd_default_marker();
    vision_params.flash_attn_type = LLAMA_FLASH_ATTN_TYPE_AUTO;
    vision_params.warmup = false;
    vision_params.image_min_tokens = img_min;
    vision_params.image_max_tokens = img_max;
    vision_params.batch_max_tokens = n_batch;

    MtmdGuard mctx;
    mctx.p = mtmd_init_from_file(mmproj_path, model.p, vision_params);
    if (mctx.p == nullptr) {
        throw_illegal_state(env, "加载视觉投影文件失败，请确认 mmproj 文件完整");
        return nullptr;
    }
    if (!mtmd_support_vision(mctx.p)) {
        throw_illegal_state(env, "这个视觉投影不支持图片输入");
        return nullptr;
    }

    const jsize n_images = jImages != nullptr ? env->GetArrayLength(jImages) : 0;
    std::vector<jint> widths;
    std::vector<jint> heights;
    if (n_images > 0) {
        if (jWidths == nullptr || jHeights == nullptr) {
            throw_illegal_state(env, "图片尺寸缺失");
            return nullptr;
        }
        if (env->GetArrayLength(jWidths) < n_images || env->GetArrayLength(jHeights) < n_images) {
            throw_illegal_state(env, "图片尺寸数量不匹配");
            return nullptr;
        }
        widths.resize(static_cast<size_t>(n_images));
        heights.resize(static_cast<size_t>(n_images));
        env->GetIntArrayRegion(jWidths, 0, n_images, widths.data());
        env->GetIntArrayRegion(jHeights, 0, n_images, heights.data());
    }

    std::vector<std::vector<unsigned char>> image_buffers;
    image_buffers.reserve(static_cast<size_t>(n_images));
    BitmapList bitmaps;
    for (jsize i = 0; i < n_images; ++i) {
        if (widths[static_cast<size_t>(i)] <= 0 || heights[static_cast<size_t>(i)] <= 0) {
            throw_illegal_state(env, "图片尺寸无效");
            return nullptr;
        }
        auto image = static_cast<jbyteArray>(env->GetObjectArrayElement(jImages, i));
        if (image == nullptr) {
            throw_illegal_state(env, "图片数据缺失");
            return nullptr;
        }
        const jsize length = env->GetArrayLength(image);
        const size_t expected = static_cast<size_t>(widths[static_cast<size_t>(i)]) * static_cast<size_t>(heights[static_cast<size_t>(i)]) * 3u;
        if (length <= 0 || static_cast<size_t>(length) != expected) {
            env->DeleteLocalRef(image);
            throw_illegal_state(env, "图片 RGB 数据长度不匹配");
            return nullptr;
        }
        image_buffers.emplace_back(static_cast<size_t>(length));
        env->GetByteArrayRegion(image, 0, length, reinterpret_cast<jbyte *>(image_buffers.back().data()));
        env->DeleteLocalRef(image);
        mtmd_bitmap * bitmap = mtmd_bitmap_init(
            static_cast<uint32_t>(widths[static_cast<size_t>(i)]),
            static_cast<uint32_t>(heights[static_cast<size_t>(i)]),
            image_buffers.back().data());
        if (bitmap == nullptr) {
            throw_illegal_state(env, "图片数据无法转换");
            return nullptr;
        }
        bitmaps.items.push_back(bitmap);
    }

    const std::string prompt = read_utf8_bytes(env, jPromptUtf8);
    if (prompt.empty()) {
        throw_illegal_state(env, "提示词为空");
        return nullptr;
    }

    mtmd_input_text input_text;
    input_text.text = prompt.c_str();
    input_text.text_len = prompt.size();
    input_text.add_special = true;
    input_text.parse_special = true;

    ChunksGuard chunks;
    chunks.p = mtmd_input_chunks_init();
    if (chunks.p == nullptr) {
        throw_illegal_state(env, "初始化多模态输入失败");
        return nullptr;
    }
    const int32_t tokenize_result = mtmd_tokenize(
        mctx.p,
        chunks.p,
        &input_text,
        bitmaps.items.empty() ? nullptr : bitmaps.items.data(),
        bitmaps.items.size());
    if (tokenize_result != 0) {
        const char * message = tokenize_result == 1
            ? "图片数量和提示词里的占位不一致"
            : "图片预处理失败，请换一张照片试试";
        throw_illegal_state(env, message);
        return nullptr;
    }

    llama_pos n_past = 0;
    const int32_t eval_result = mtmd_helper_eval_chunks(
        mctx.p,
        lctx.p,
        chunks.p,
        0,
        0,
        n_batch,
        true,
        &n_past);
    if (eval_result != 0) {
        if (g_cancel.load()) {
            return to_byte_array(env, std::string());
        }
        throw_illegal_state(env, "本地模型推理失败（内存可能不够，或模型文件不受支持）");
        return nullptr;
    }
    if (g_cancel.load()) {
        return to_byte_array(env, std::string());
    }

    SamplerGuard chain;
    llama_sampler_chain_params sampler_params = llama_sampler_chain_default_params();
    sampler_params.no_perf = true;
    chain.p = llama_sampler_chain_init(sampler_params);
    if (chain.p == nullptr) {
        throw_illegal_state(env, "初始化采样器失败");
        return nullptr;
    }
    llama_sampler_chain_add(chain.p, llama_sampler_init_greedy());

    BatchGuard batch_guard;
    batch_guard.batch = llama_batch_init(1, 0, 1);
    batch_guard.initialized = true;
    llama_batch & batch = batch_guard.batch;

    const llama_vocab * vocab = llama_model_get_vocab(model.p);
    std::string output;
    output.reserve(192);

    for (int i = 0; i < n_predict; ++i) {
        if (g_cancel.load()) break;
        const llama_token id = llama_sampler_sample(chain.p, lctx.p, -1);
        if (llama_vocab_is_eog(vocab, id)) break;

        char stack_buffer[256];
        int32_t piece_length = llama_token_to_piece(vocab, id, stack_buffer, sizeof(stack_buffer), 0, false);
        std::string piece;
        if (piece_length >= 0) {
            piece.assign(stack_buffer, static_cast<size_t>(piece_length));
        } else {
            const size_t needed = static_cast<size_t>(-piece_length);
            piece.resize(needed);
            piece_length = llama_token_to_piece(vocab, id, piece.data(), static_cast<int32_t>(needed), 0, false);
            if (piece_length < 0) piece.clear();
            else piece.resize(static_cast<size_t>(piece_length));
        }
        output.append(piece);
        if (output.size() > 4096) break;

        batch.n_tokens = 1;
        batch.token[0] = id;
        batch.pos[0] = n_past;
        batch.n_seq_id[0] = 1;
        batch.seq_id[0][0] = 0;
        batch.logits[0] = 1;
        const int32_t decode_result = llama_decode(lctx.p, batch);
        if (decode_result != 0) {
            if (g_cancel.load()) break;
            throw_illegal_state(env, "本地模型生成标题时出错");
            return nullptr;
        }
        ++n_past;
        if (n_past >= n_ctx - 1) break;
    }

    if (g_cancel.load()) {
        return to_byte_array(env, std::string());
    }
    const std::string cleaned = trim_incomplete_utf8(output);
    return to_byte_array(env, cleaned);
}

extern "C" JNIEXPORT void JNICALL
Java_com_shouji_notes_data_LocalTitleEngine_nativeCancel(JNIEnv * /*env*/, jobject /*thiz*/) {
    g_cancel.store(true);
}
