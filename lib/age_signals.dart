import 'package:flutter/services.dart';
import 'package:slidemix/logger.dart';

/// Queries Apple's Declared Age Range API (iOS) and Google Play Age Signals API
/// (Android) to determine whether Firebase Analytics collection may be enabled.
///
/// Per Google Play Age Signals policy, the returned age signal is NEVER logged
/// or forwarded to Firebase Analytics or Crashlytics; it is used solely in
/// memory to toggle analytics collection on or off.
class AgeSignalsService {
  static const _channel = MethodChannel('com.feelsoftware.slidemix.age_signals');
  static const _methodCheckAgeSignals = 'checkAgeSignals';
  static const _adultThreshold = 18;

  const AgeSignalsService._();

  static Future<void> checkAndApplyAnalyticsPolicy() async {
    final allowAnalytics = await _shouldAllowAnalytics();
    await Logger.setAnalyticsEnabled(allowAnalytics);
  }

  static Future<bool> _shouldAllowAnalytics() async {
    try {
      final result = await _channel.invokeMapMethod<String, dynamic>(
        _methodCheckAgeSignals,
      );
      if (result == null) return false;

      final status = result['status'] as String?;
      final lowerBound = result['lowerBound'] as int?;

      switch (status) {
        case 'not_required':
          return true;
        case 'shared':
          return lowerBound != null && lowerBound >= _adultThreshold;
        case 'declined':
        case 'supervised':
        case 'unavailable':
        default:
          return false;
      }
    } on MissingPluginException {
      // Non-mobile platform without native implementation
      return false;
    } catch (_) {
      // Fail-safe: default to privacy when age signal cannot be determined
      return false;
    }
  }
}
