#include <jni.h>
#include <transcribe.h>

#include <cstring>

static void fail(JNIEnv * env, int status) {
    env->ThrowNew(env->FindClass("java/io/IOException"), transcribe_status_string(status));
}

extern "C" JNIEXPORT jlong JNICALL
Java_coredevices_util_transcription_GigaAmNative_open(JNIEnv * env, jobject, jstring path, jint threads) {
    transcribe_log_set(nullptr, nullptr);
    transcribe_session_params params;
    transcribe_session_params_init(&params);
    params.n_threads = threads;

    transcribe_session * session = nullptr;
    const char *         chars   = env->GetStringUTFChars(path, nullptr);
    transcribe_status    status  = transcribe_open(chars, nullptr, &params, &session);
    env->ReleaseStringUTFChars(path, chars);
    if (status != TRANSCRIBE_OK) {
        fail(env, status);
        return 0;
    }
    return reinterpret_cast<jlong>(session);
}

// Returns the text as UTF-8 bytes: JNI strings use modified UTF-8.
extern "C" JNIEXPORT jbyteArray JNICALL
Java_coredevices_util_transcription_GigaAmNative_run(JNIEnv * env, jobject, jlong handle, jfloatArray samples) {
    auto *            session = reinterpret_cast<transcribe_session *>(handle);
    jfloat *          data    = env->GetFloatArrayElements(samples, nullptr);
    transcribe_status status  = transcribe_run(session, data, env->GetArrayLength(samples), nullptr);
    env->ReleaseFloatArrayElements(samples, data, JNI_ABORT);
    if (status != TRANSCRIBE_OK) {
        fail(env, status);
        return nullptr;
    }

    const char * text   = transcribe_full_text(session);
    auto         size   = static_cast<jsize>(text ? std::strlen(text) : 0);
    jbyteArray   result = env->NewByteArray(size);
    env->SetByteArrayRegion(result, 0, size, reinterpret_cast<const jbyte *>(text));
    return result;
}
