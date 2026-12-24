using UnityEditor;
using UnityEditor.Build;
using UnityEngine;
using UnityEngine.Rendering;

namespace HitandFut.Editor
{
    /// <summary>One-click Android player settings that match the design (Design §3.3, §5): IL2CPP, ARM64, minSdk 26, landscape, Vulkan + GLES3.</summary>
    public static class AndroidSetup
    {
        [MenuItem("HitandFut/Configure Android Player Settings")]
        public static void Configure()
        {
            PlayerSettings.companyName = "HitandFut";
            PlayerSettings.productName = "HitandFut";
            PlayerSettings.SetApplicationIdentifier(NamedBuildTarget.Android, "com.hitandfut.producer");
            PlayerSettings.SetScriptingBackend(NamedBuildTarget.Android, ScriptingImplementation.IL2CPP);
            PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64;
            PlayerSettings.Android.minSdkVersion = AndroidSdkVersions.AndroidApiLevel26;
            PlayerSettings.defaultInterfaceOrientation = UIOrientation.AutoRotation;
            PlayerSettings.allowedAutorotateToPortrait = false; PlayerSettings.allowedAutorotateToPortraitUpsideDown = false;
            PlayerSettings.allowedAutorotateToLandscapeLeft = true; PlayerSettings.allowedAutorotateToLandscapeRight = true;
            PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.Android, false);
            PlayerSettings.SetGraphicsAPIs(BuildTarget.Android, new[] { GraphicsDeviceType.Vulkan, GraphicsDeviceType.OpenGLES3 });
            PlayerSettings.Android.startInFullscreen = true;
            EditorUserBuildSettings.buildAppBundle = false;               // APK while spiking; AAB for the store later
#if UNITY_6000_0_OR_NEWER
            PlayerSettings.Android.applicationEntry = AndroidApplicationEntry.Activity;   // plain Activity: simplest for the native plugin hand-off
#endif
            AssetDatabase.SaveAssets();
            Debug.Log("[HitandFut] Android player settings applied (IL2CPP, ARM64, minSdk 26, landscape, Vulkan+GLES3). Switch the build target to Android before building.");
        }
    }
}
