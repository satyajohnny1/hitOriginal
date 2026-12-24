using System.Collections.Generic;
using System.IO;
using UnityEditor;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.SceneManagement;
using HitandFut.Spikes;
#if HF_URP
using UnityEngine.Rendering;
using UnityEngine.Rendering.Universal;
#endif

namespace HitandFut.Editor
{
    /// <summary>Creates the two spike scenes so nobody has to build them by hand. Menu: HitandFut ▸ Spikes.</summary>
    public static class SpikeSceneBuilder
    {
        const string Dir = "Assets/HitandFut/Spikes";
        const string CharacterPrefKey = "HF_S2_CharacterPrefab";

        [MenuItem("HitandFut/Spikes/Create S1 scene (bridge round trip)")]
        public static void CreateS1()
        {
            var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
            var cam = new GameObject("Main Camera", typeof(Camera), typeof(AudioListener)); cam.tag = "MainCamera"; cam.GetComponent<Camera>().backgroundColor = new Color(0.06f, 0.08f, 0.1f); cam.GetComponent<Camera>().clearFlags = CameraClearFlags.SolidColor;
            new GameObject("SpikeS1", typeof(SpikeS1Controller));
            Save(scene, "SpikeS1");
        }

        [MenuItem("HitandFut/Spikes/Set S2 character prefab from selection")]
        public static void SetCharacter()
        {
            var go = Selection.activeObject as GameObject;
            if (go == null || PrefabUtility.GetPrefabAssetType(go) == PrefabAssetType.NotAPrefab) { EditorUtility.DisplayDialog("S2", "Select a character PREFAB (or model) in the Project window first.", "OK"); return; }
            EditorPrefs.SetString(CharacterPrefKey, AssetDatabase.GetAssetPath(go)); Debug.Log("[S2] character prefab: " + AssetDatabase.GetAssetPath(go));
        }

        [MenuItem("HitandFut/Spikes/Create S2 scene (lit room + characters + PerfProbe)")]
        public static void CreateS2()
        {
            var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
            Directory.CreateDirectory(Dir);
            var floorMat = Mat("Floor", Checker(), 0.55f); var wallMat = Mat("Wall", null, 0.1f, new Color(0.75f, 0.62f, 0.5f));
            Prim(PrimitiveType.Plane, "Floor", new Vector3(0, 0, 3), Vector3.one * 0.9f, floorMat);
            Prim(PrimitiveType.Cube, "BackWall", new Vector3(0, 2.5f, 7.5f), new Vector3(9, 5, 0.2f), wallMat);
            Prim(PrimitiveType.Cube, "LeftWall", new Vector3(-4.5f, 2.5f, 3), new Vector3(0.2f, 5, 9), wallMat);
            for (var i = 0; i < 6; i++) Prim(PrimitiveType.Cube, "Prop" + i, new Vector3(-3.5f + i * 1.4f, 0.4f, 6.4f), new Vector3(0.7f, 0.8f, 0.7f), Mat("Prop" + i, null, 0.3f, Color.HSVToRGB(i / 6f, 0.4f, 0.7f)));

            var sun = new GameObject("Key Light (warm)"); var l = sun.AddComponent<Light>(); l.type = LightType.Directional; l.color = new Color(1f, 0.82f, 0.62f); l.intensity = 1.3f; l.shadows = LightShadows.Soft; sun.transform.rotation = Quaternion.Euler(48, -30, 0);
            for (var i = 0; i < 2; i++) { var p = new GameObject("Fill " + i); var pl = p.AddComponent<Light>(); pl.type = LightType.Point; pl.range = 8; pl.intensity = 1.2f; pl.color = i == 0 ? new Color(1, .7f, .45f) : new Color(.6f, .75f, 1); p.transform.position = new Vector3(i == 0 ? -2.5f : 2.5f, 3, 3.5f); }

            var path = EditorPrefs.GetString(CharacterPrefKey, ""); var prefab = string.IsNullOrEmpty(path) ? null : AssetDatabase.LoadAssetAtPath<GameObject>(path);
            for (var i = 0; i < 3; i++)
            {
                GameObject c;
                if (prefab != null) c = (GameObject)PrefabUtility.InstantiatePrefab(prefab);
                else { c = GameObject.CreatePrimitive(PrimitiveType.Capsule); c.GetComponent<Renderer>().sharedMaterial = Mat("PlaceholderChar", null, 0.4f, new Color(0.96f, 0.72f, 0.23f)); c.transform.localScale = new Vector3(0.6f, 0.9f, 0.6f); }
                c.name = "Character " + i; c.transform.position = new Vector3(-1.5f + i * 1.5f, prefab != null ? 0 : 0.9f, 2.5f + (i == 1 ? 0.8f : 0f)); c.transform.rotation = Quaternion.Euler(0, 180, 0);
            }

            var cam = new GameObject("Main Camera", typeof(Camera), typeof(AudioListener)); cam.tag = "MainCamera"; cam.transform.position = new Vector3(0, 1.5f, -1.5f); cam.transform.rotation = Quaternion.Euler(8, 0, 0);
            cam.GetComponent<Camera>().fieldOfView = 45;
#if HF_URP
            var data = cam.AddComponent<UniversalAdditionalCameraData>(); data.renderPostProcessing = true;
            var profile = ScriptableObject.CreateInstance<VolumeProfile>(); var bloom = profile.Add<Bloom>(true); bloom.intensity.Override(0.5f); bloom.threshold.Override(1f);
            var vig = profile.Add<Vignette>(true); vig.intensity.Override(0.3f); AssetDatabase.CreateAsset(profile, Dir + "/S2Volume.asset");
            var vol = new GameObject("Global Volume").AddComponent<Volume>(); vol.isGlobal = true; vol.sharedProfile = profile;
#endif
            new GameObject("PerfProbe", typeof(PerfProbe)).GetComponent<PerfProbe>().label = "medium";
            Save(scene, "SpikeS2");
            Debug.Log("[S2] scene created" + (prefab == null ? " with capsule placeholders (use 'Set S2 character prefab from selection' to test a real character, then recreate)." : " with your character prefab."));
        }

        static void Save(Scene scene, string name)
        {
            Directory.CreateDirectory(Dir); var path = Dir + "/" + name + ".unity"; EditorSceneManager.SaveScene(scene, path);
            var list = new List<EditorBuildSettingsScene>(EditorBuildSettings.scenes); if (!list.Exists(s => s.path == path)) list.Add(new EditorBuildSettingsScene(path, true));
            EditorBuildSettings.scenes = list.ToArray(); Debug.Log("[HitandFut] saved " + path + " and added it to Build Settings.");
        }

        static GameObject Prim(PrimitiveType t, string name, Vector3 pos, Vector3 scale, Material m) { var g = GameObject.CreatePrimitive(t); g.name = name; g.transform.position = pos; g.transform.localScale = scale; g.GetComponent<Renderer>().sharedMaterial = m; return g; }

        static Material Mat(string name, Texture2D tex, float smooth, Color? color = null)
        {
            var shader = Shader.Find("Universal Render Pipeline/Lit") ?? Shader.Find("Standard"); var m = new Material(shader) { name = name };
            if (color.HasValue) m.color = color.Value; if (tex != null) { m.mainTexture = tex; m.mainTextureScale = new Vector2(6, 6); }
            m.SetFloat("_Smoothness", smooth); Directory.CreateDirectory(Dir); AssetDatabase.CreateAsset(m, Dir + "/" + name + ".mat"); return m;
        }

        static Texture2D Checker()
        {
            var t = new Texture2D(64, 64) { filterMode = FilterMode.Bilinear, wrapMode = TextureWrapMode.Repeat };
            for (var y = 0; y < 64; y++) for (var x = 0; x < 64; x++) t.SetPixel(x, y, ((x / 32 + y / 32) % 2 == 0) ? new Color(0.85f, 0.85f, 0.85f) : new Color(0.25f, 0.25f, 0.28f)); t.Apply();
            AssetDatabase.CreateAsset(t, Dir + "/Checker.asset"); return t;
        }
    }
}
