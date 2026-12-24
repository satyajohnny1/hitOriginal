#if UNITY_ANDROID
using UnityEngine;

namespace HitandFut.Bridge
{
    /// <summary>JNI transport to com.hitandfut.producer.plugin.UnityBridge (shipped as Plugins/Android/hitandfut-plugin.aar).</summary>
    public class AndroidGameBridge : IGameBridge
    {
        const string PluginClass = "com.hitandfut.producer.plugin.UnityBridge";
        readonly AndroidJavaClass plugin;
        public string Name => "android-jni";

        public AndroidGameBridge()
        {
            plugin = new AndroidJavaClass(PluginClass);
            using (var unity = new AndroidJavaClass("com.unity3d.player.UnityPlayer"))
            using (var activity = unity.GetStatic<AndroidJavaObject>("currentActivity"))
            {
                var status = plugin.CallStatic<string>("init", activity);
                Debug.Log("[HitandFut] bridge init: " + status);
            }
        }

        public string Send(string requestJson) => plugin.CallStatic<string>("send", requestJson);

        /// <summary>Launch a native Android screen on top of Unity (Spike S1: placeholder DataHubActivity).</summary>
        public void OpenNative(string screenId, string argsJson = "{}")
        {
            using (var unity = new AndroidJavaClass("com.unity3d.player.UnityPlayer"))
            using (var activity = unity.GetStatic<AndroidJavaObject>("currentActivity"))
                plugin.CallStatic("openNative", activity, screenId, argsJson);
        }
    }
}
#endif
