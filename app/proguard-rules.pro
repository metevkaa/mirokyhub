# JS bridge methods are called by name.
-keepclassmembers class org.metevka.releases.web.WebBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# DownloadManager delivers ACTION_DOWNLOAD_COMPLETE to this receiver via the framework.
-keep class * extends android.content.BroadcastReceiver {
    public void onReceive(android.content.Context, android.content.Intent);
}
