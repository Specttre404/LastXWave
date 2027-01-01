#include <jni.h>

#include <fileref.h>
#include <tag.h>
#include <audioproperties.h>
#include <tpropertymap.h>
#include <tstringlist.h>

#include <string>

namespace {

std::string jstringToUtf8(JNIEnv* env, jstring jstr) {
    if (jstr == nullptr) return "";
    const char* chars = env->GetStringUTFChars(jstr, nullptr);
    if (chars == nullptr) return "";
    std::string str(chars);
    env->ReleaseStringUTFChars(jstr, chars);
    return str;
}

}  // namespace

extern "C" JNIEXPORT jlongArray JNICALL
Java_com_specttre404_lastxwave_data_metadata_TagLibNativeBridge_nativeReadAudioProperties(
    JNIEnv* env,
    jobject,
    jstring jfilePath) {
    if (jfilePath == nullptr) return nullptr;
    const std::string filePath = jstringToUtf8(env, jfilePath);
    if (filePath.empty()) return nullptr;

    TagLib::FileRef ref(filePath.c_str());
    if (ref.isNull() || ref.audioProperties() == nullptr) {
        return nullptr;
    }

    const TagLib::AudioProperties* props = ref.audioProperties();
    const jlong fill[4] = {
        static_cast<jlong>(props->sampleRate()),
        static_cast<jlong>(props->bitrate()),
        static_cast<jlong>(props->channels()),
        static_cast<jlong>(props->lengthInMilliseconds())
    };

    jlongArray result = env->NewLongArray(4);
    if (result == nullptr) return nullptr;
    env->SetLongArrayRegion(result, 0, 4, fill);
    return result;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_specttre404_lastxwave_data_metadata_TagLibNativeBridge_nativeWriteMetadataAndLyrics(
    JNIEnv* env,
    jobject,
    jstring jfilePath,
    jstring jtitle,
    jstring jartist,
    jstring jalbum,
    jstring jsyncedLyrics) {
    if (jfilePath == nullptr) return JNI_FALSE;
    const std::string filePath = jstringToUtf8(env, jfilePath);
    if (filePath.empty()) return JNI_FALSE;

    TagLib::FileRef ref(filePath.c_str());
    if (ref.isNull() || ref.tag() == nullptr) {
        return JNI_FALSE;
    }

    TagLib::Tag* tag = ref.tag();
    if (jtitle != nullptr) {
        const std::string title = jstringToUtf8(env, jtitle);
        tag->setTitle(TagLib::String(title, TagLib::String::UTF8));
    }
    if (jartist != nullptr) {
        const std::string artist = jstringToUtf8(env, jartist);
        tag->setArtist(TagLib::String(artist, TagLib::String::UTF8));
    }
    if (jalbum != nullptr) {
        const std::string album = jstringToUtf8(env, jalbum);
        tag->setAlbum(TagLib::String(album, TagLib::String::UTF8));
    }

    if (jsyncedLyrics != nullptr) {
        const std::string lyrics = jstringToUtf8(env, jsyncedLyrics);
        if (!lyrics.empty()) {
            TagLib::PropertyMap props = ref.properties();
            props["LYRICS"] = TagLib::StringList(TagLib::String(lyrics, TagLib::String::UTF8));
            ref.setProperties(props);
        }
    }

    return ref.save() ? JNI_TRUE : JNI_FALSE;
}
