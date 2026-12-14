package io.github.covershift.audioem

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder

class BenchFixtureService : Service() {
    private val fixture = Binder().apply { attachInterface(null, BinderProbeRules.FIXTURE_DESCRIPTOR) }
    override fun onBind(intent: Intent?): IBinder = fixture
}
