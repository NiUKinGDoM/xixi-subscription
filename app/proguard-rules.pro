# ══════════════════════════════════════════════════════════════════
#  R8 混淆 / 瘦身规则（2026-12-20 启用，照搬徒步小记 + 本工程适配）
#
#  原则：**只保留"运行时要靠名字找"的东西**。
#  别整包 -keep（`-keep class com.xixi.** { *; }` 那种），那样等于没混淆，
#  体积也不会降 —— 混淆的收益大头是"删掉没用的代码 + 缩短名字"。
#
#  本工程里真正靠名字工作的只有四类：
#    ① Room 生成的 `*_Impl`（Room 反射按名字加载）
#    ② kotlinx.serialization 的 @Serializable（备份 encode/decode）
#    ③ Manifest 里声明的 Receiver / Widget（系统按类名实例化）
#    ④ 崩溃兜底要打印的异常类名（可读性，不是功能）
# ══════════════════════════════════════════════════════════════════

# ── 崩溃堆栈可读性 ─────────────────────────────────────────────
# 不加这两行，线上崩溃只有 `a.a.a(Unknown Source)`，连行号都没有，
# 等于把"能查 bug"这条路自己堵死。配合 mapping.txt 可以还原成真实类名。
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# 注解、内部类、泛型签名：Room / Compose / Kotlin / Serialization 都要读
-keepattributes *Annotation*,InnerClasses,Signature,Exceptions,EnclosingMethod

# ── Room ──────────────────────────────────────────────────────
# Room 2.8 自带 consumer rules，这里只做"保险"（多一条不会有害，少一条可能崩）
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-dontwarn androidx.room.paging.**

# ── kotlinx.serialization（备份走 Json.encodeToString(serializer()）──
# 本工程的 BackupFile / Subscription 等用 @Serializable + Companion.serializer()，
# 编译器生成的 serializer 必须保留，否则云端备份恢复直接崩。
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# ── 异常类名 ──────────────────────────────────────────────────
# CrashGuard 会把 `e.javaClass.simpleName` 写进诊断；混淆后变成 "a"，诊断就没用了。
-keepnames class * extends java.lang.Throwable

# ── 系统按类名实例化的组件（Manifest 声明）────────────────────
# AlarmReceiver / ActionReceiver / BootReceiver / SubnookWidgetReceiver 由系统
# 按 Manifest 里的 android:name 反射创建，R8 默认会保留 Manifest 引用的类，
# 这里再兜一层，防止 Glance/AppWidget .provider 元数据里的类名被改。
-keep class com.xixi.subscription.notify.**Receiver { *; }
-keep class com.xixi.subscription.widget.** { *; }

# ── 第三方库的"检查类是否存在" ────────────────────────────────
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**

# ── 第三方库：只保名字，不保代码 ──────────────────────────────
# OkHttp 按平台选 TLS 实现用 Class.forName；backdrop(液态玻璃) 同理，
# 类被改名之后 forName 找不到 → 静默降级或直接抛异常。保名字几乎不影响体积。
-keepnames class okhttp3.** { *; }
-keepnames class io.github.kyant0.** { *; }
