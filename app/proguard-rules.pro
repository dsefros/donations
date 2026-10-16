# AndroidViewModel is created reflectively by the Android lifecycle factory.
-keepclassmembers class com.orthodox.charity.payment.PaymentViewModel {
    public <init>(android.app.Application);
}

# Preserve the cross-process Parcelable contract of the vendor SDK.
-keep,allowoptimization class com.skytech.smartskyposlib.** implements android.os.Parcelable {
    *;
}

# Keep the AIDL wire adapters while allowing the rest of the application to shrink.
-keep,allowoptimization class com.skytech.smartskyposlib.ISmartSkyPos$Stub { *; }
-keep,allowoptimization class com.skytech.smartskyposlib.ISmartSkyPos$Stub$Proxy { *; }
-keep,allowoptimization class com.skytech.smartskyposlib.StateCallback$Stub { *; }
-keep,allowoptimization class com.skytech.smartskyposlib.TransactionCallback$Stub { *; }
