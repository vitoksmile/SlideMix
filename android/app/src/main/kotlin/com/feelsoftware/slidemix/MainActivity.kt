package com.feelsoftware.slidemix

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import com.feelsoftware.slidemix.agesignals.AgeSignalsMethodChannel
import com.feelsoftware.slidemix.capability.VideoCapabilityMethodChannel
import com.feelsoftware.slidemix.ffmpeg.FFmpegMethodChannel
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine

class MainActivity : FlutterFragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        FFmpegMethodChannel.attach(flutterEngine)
        VideoCapabilityMethodChannel.attach(flutterEngine)
        AgeSignalsMethodChannel.attach(flutterEngine, this)
    }
}
