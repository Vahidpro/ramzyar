# ProGuard / R8 rules for Ramzyar
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class ir.ramzyar.app.MainActivity { *; }
-keep class ir.ramzyar.app.source.SmsOtpReceiver { *; }
-keep class ir.ramzyar.app.notification.CopyOtpActionReceiver { *; }
