-keep class com.dd.took.** { *; }
-keepclassmembers class com.dd.took.data.remote.dto.** { *; }
-keepclassmembers class com.dd.took.domain.model.LogEvent { *; }
-keepclassmembers class com.dd.took.domain.model.LogEvent$* { *; }

# Moshi
-keepclasseswithmembers class * {
    @com.squareup.moshi.* <methods>;
}
-keep @com.squareup.moshi.JsonQualifier interface *
-keepclassmembers @com.squareup.moshi.JsonClass class * extends java.lang.Enum {
    <fields>;
    **[] values();
}

# Retrofit
-keepattributes Signature
-keepattributes Exceptions
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }

# Google API Client (Calendar 등 모든 API 모델의 리플렉션 보호)
 -keep class com.google.api.client.** { *; }
 -keep interface com.google.api.client.** { *; }
 -keep class com.google.api.services.** { *; }
 -keep interface com.google.api.services.** { *; }
 -keep class com.google.api.client.googleapis.** { *; }

 # Google API Client는 @Key 어노테이션으로 JSON 매핑함
 -keepclassmembers class * {
     @com.google.api.client.util.Key <fields>;
 }

 # Jackson/Gson factory (런타임 로딩)
 -keep class com.google.api.client.json.** { *; }

 # 경고 무시 (Apache HttpClient 등 빌드에서 제외된 의존성)
 -dontwarn com.google.api.client.**
 -dontwarn com.google.api.services.**
 -dontwarn org.apache.http.**
 -dontwarn org.joda.time.**

# Firebase Firestore
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firestore.** { *; }
-keepclassmembers class com.google.firebase.firestore.** { *; }
-dontwarn com.google.firebase.firestore.**
-dontwarn com.google.firestore.**

# Protocol Buffers (Firestore 내부 직렬화)
-keep class com.google.protobuf.** { *; }
-keepclassmembers class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**

# gRPC (Firestore 네트워크 스택)
-keep class io.grpc.** { *; }
-keep interface io.grpc.** { *; }
-dontwarn io.grpc.**

# 선택적 의존성 경고 무시 (Tink, Conscrypt, javax annotations 등)
-dontwarn com.google.crypto.tink.**
-dontwarn org.conscrypt.**
-dontwarn javax.annotation.**
-dontwarn javax.lang.model.element.Modifier
