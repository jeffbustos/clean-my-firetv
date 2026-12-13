package io.idiotbox;
public class App extends android.app.Application {
    @Override public void onCreate() { super.onCreate(); Prefs.init(this); }
}
