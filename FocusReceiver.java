package com.koc.hatirlatici;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Odak süresi bitince çalışır. */
public class FocusReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Focus.finish(c);
    }
}
