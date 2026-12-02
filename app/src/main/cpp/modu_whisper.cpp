// SPDX-License-Identifier: GPL-3.0-only
// Ponte JNI fina do ModuBoard sobre o whisper.cpp (CPU, sem rede).
#include <jni.h>
#include <android/log.h>
#include <string>
#include "whisper.h"

#define TAG "ModuWhisper"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jlong JNICALL
Java_helium314_keyboard_latin_moduboard_voice_ModuWhisper_initContext(
        JNIEnv *env, jobject /*thiz*/, jstring model_path) {
    if (model_path == nullptr) return 0;
    const char *path = env->GetStringUTFChars(model_path, nullptr);
    if (path == nullptr) return 0;

    whisper_context_params cparams = whisper_context_default_params();
    cparams.use_gpu = false;
    struct whisper_context *ctx = whisper_init_from_file_with_params(path, cparams);
    env->ReleaseStringUTFChars(model_path, path);

    if (ctx == nullptr) {
        LOGE("falha ao carregar o modelo");
        return 0;
    }
    LOGI("modelo carregado");
    return reinterpret_cast<jlong>(ctx);
}

JNIEXPORT jstring JNICALL
Java_helium314_keyboard_latin_moduboard_voice_ModuWhisper_transcribePcm(
        JNIEnv *env, jobject /*thiz*/, jlong context_ptr, jfloatArray pcm,
        jstring language, jint threads) {
    auto *ctx = reinterpret_cast<struct whisper_context *>(context_ptr);
    if (ctx == nullptr || pcm == nullptr) return env->NewStringUTF("");

    const jsize length = env->GetArrayLength(pcm);
    if (length <= 0) return env->NewStringUTF("");
    jfloat *samples = env->GetFloatArrayElements(pcm, nullptr);
    if (samples == nullptr) return env->NewStringUTF("");

    const char *lang = language != nullptr ? env->GetStringUTFChars(language, nullptr) : nullptr;

    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.print_realtime = false;
    params.print_progress = false;
    params.print_timestamps = false;
    params.print_special = false;
    params.translate = false;
    params.language = lang != nullptr ? lang : "pt";
    params.detect_language = false;
    params.n_threads = threads > 0 ? threads : 4;
    params.offset_ms = 0;
    params.no_context = true;
    params.single_segment = false;
    params.suppress_blank = true;

    std::string text;
    if (whisper_full(ctx, params, samples, length) == 0) {
        const int segments = whisper_full_n_segments(ctx);
        for (int i = 0; i < segments; i++) {
            const char *segment = whisper_full_get_segment_text(ctx, i);
            if (segment != nullptr) text += segment;
        }
    } else {
        LOGE("whisper_full falhou");
    }

    if (lang != nullptr) env->ReleaseStringUTFChars(language, lang);
    env->ReleaseFloatArrayElements(pcm, samples, JNI_ABORT);
    return env->NewStringUTF(text.c_str());
}

JNIEXPORT void JNICALL
Java_helium314_keyboard_latin_moduboard_voice_ModuWhisper_releaseContext(
        JNIEnv * /*env*/, jobject /*thiz*/, jlong context_ptr) {
    auto *ctx = reinterpret_cast<struct whisper_context *>(context_ptr);
    if (ctx != nullptr) whisper_free(ctx);
}

} // extern "C"
