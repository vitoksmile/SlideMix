package com.feelsoftware.slidemix.agesignals

import android.app.Activity
import com.google.android.play.agesignals.AgeSignalsAccessRequest
import com.google.android.play.agesignals.AgeSignalsManager
import com.google.android.play.agesignals.AgeSignalsManagerFactory
import com.google.android.play.agesignals.AgeSignalsRequest
import com.google.android.play.agesignals.ApplicableAgeFeaturesRequest
import com.google.android.play.agesignals.model.AgeSignalsStatus
import com.google.android.play.agesignals.model.ApplicableAgeFeature
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

class AgeSignalsMethodChannel(
    private val activity: Activity,
) : MethodChannel.MethodCallHandler {

    private val ageSignalsManager: AgeSignalsManager by lazy {
        AgeSignalsManagerFactory.create(activity.applicationContext)
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            METHOD_CHECK_AGE_SIGNALS -> checkAgeSignals(result)
            else -> result.notImplemented()
        }
    }

    private fun checkAgeSignals(result: MethodChannel.Result) {
        try {
            val featuresRequest = ApplicableAgeFeaturesRequest.builder().build()
            ageSignalsManager.getApplicableAgeFeatures(featuresRequest)
                .addOnSuccessListener { featuresResult ->
                    val features = featuresResult.features().orEmpty()
                    if (!features.contains(ApplicableAgeFeature.MANDATORY_SHARING)) {
                        result.success(mapOf("status" to "not_required"))
                        return@addOnSuccessListener
                    }
                    requestAgeSignalsAccess(result)
                }
                .addOnFailureListener {
                    result.success(mapOf("status" to "unavailable"))
                }
        } catch (_: Throwable) {
            result.success(mapOf("status" to "unavailable"))
        }
    }

    private fun requestAgeSignalsAccess(result: MethodChannel.Result) {
        val accessRequest = AgeSignalsAccessRequest.builder()
            .setActivity(activity)
            .build()
        ageSignalsManager.requestAgeSignalsAccess(accessRequest)
            .addOnSuccessListener { accessResult ->
                when (accessResult.ageSignalsStatus()) {
                    AgeSignalsStatus.SHARED -> fetchAgeSignals(result)
                    AgeSignalsStatus.NOT_SHARED -> result.success(mapOf("status" to "declined"))
                    else -> result.success(mapOf("status" to "unavailable"))
                }
            }
            .addOnFailureListener {
                result.success(mapOf("status" to "unavailable"))
            }
    }

    private fun fetchAgeSignals(result: MethodChannel.Result) {
        val request = AgeSignalsRequest.builder().build()
        ageSignalsManager.checkAgeSignals(request)
            .addOnSuccessListener { ageSignalsResult ->
                val ageLower = ageSignalsResult.ageLower()
                val ageUpper = ageSignalsResult.ageUpper()
                if (ageLower == null && ageUpper == null) {
                    result.success(mapOf("status" to "unavailable"))
                } else {
                    result.success(
                        mapOf(
                            "status" to "shared",
                            "lowerBound" to ageLower,
                            "upperBound" to ageUpper,
                        ),
                    )
                }
            }
            .addOnFailureListener {
                result.success(mapOf("status" to "unavailable"))
            }
    }

    companion object {
        private const val NAME = "com.feelsoftware.slidemix.age_signals"
        private const val METHOD_CHECK_AGE_SIGNALS = "checkAgeSignals"

        fun attach(flutterEngine: FlutterEngine, activity: Activity) {
            MethodChannel(
                flutterEngine.dartExecutor.binaryMessenger,
                NAME,
            ).setMethodCallHandler(AgeSignalsMethodChannel(activity))
        }
    }
}
