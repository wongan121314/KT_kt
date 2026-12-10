# MAJOR
    - removed ktDebugger
    - removed Context.ktUriTOFileName(uri: Uri)
# MINOR
    - added setCustomView()  to KtNotification
    - added ktRemoteView;ktButtonRemote(),ktTextViewRemote(),ktImageButtonRemote(),etc
    - added  KtBroadcastReceiver() abstract member: onIntent instead of onReCelve
    - added ktPendingIntent():works on etcbroadcast(),activity() and service()
    - added .onIntent() . it works on activity ,service and broadcast classes ```override fun onIntent(intent:intent){}```
# UPDATE
    - KtService(),  it now used onIntent   instead of onStartCommand
    - .freezeX:  may be add other options too
    - put onXxxxAsync alternative method on each lifecycle of the componentsActivity,   service etc
    - need to work around easy way like css on the drawable to the views
    - add documentation
    - updated .play()  for keMediaPlayer to  fall safe on erros
    - updated KtNotification to support RemoteViews,

---

# NOTE
    androidx.activity:activity-ktx:1.12.3
    androidx.constraintlayout:constraintlayout:2.2.2
    io.ktor:ktor-server-core:3.3.3
    io.ktor:ktor-server-cio:3.3.3
    io.ktor:ktor-client-cio:3.3.3
    io.ktor:ktor-client-core:3.3.3
---
# TODOS
    - unify ktIntent and ktPendingIntent
    
    
Priority 1 — Common notification widgets
1. ktImageButtonRemote()
2. ktChronometerRemote()
3. ktTextClockRemote()
4. ktFrameRemote()
5. ktGridRemote()
Priority 2 — Interactive widgets
6. ktCheckBoxRemote()
7. ktSwitchRemote()
8. ktRadioButtonRemote()
9. ktRadioGroupRemote()

Priority 3 — Collection and advanced layouts
10. ktListViewRemote()
11. ktGridViewRemote()
12. ktViewFlipperRemote()
13. ktStackRemote()
14. ktAdapterViewFlipperRemote()

One distinction: Android's RemoteViews supports these classes, but some collection features have additional restrictions and are primarily designed for app widgets. We should test each one in an actual notification before including it as a supported KT_kt feature.    