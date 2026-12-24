using System;
using System.IO;
using System.Text;
using UnityEngine;
using HitandFut.Bridge;

namespace HitandFut.Spikes
{
    /// <summary>
    /// Spike S1: Unity -> Kotlin bridge round trip -> native Android Activity -> back. Tap "RUN S1" on the phone, then send us spike-s1.txt.
    /// In the Editor the same buttons run against the local Kotlin process (everything except "Open native screen").
    /// </summary>
    public class SpikeS1Controller : MonoBehaviour
    {
        GameBridge bridge; readonly StringBuilder log = new StringBuilder(); Vector2 scroll; bool failed;

        void Start()
        {
            Application.targetFrameRate = 30;
            try { bridge = GameBridge.CreateDefault(); Add("transport: " + bridge.Transport.Name); }
            catch (Exception e) { Add("INIT FAILED: " + e.Message); failed = true; }
        }

        void Add(string s) { log.AppendLine(s); Debug.Log("[S1] " + s); }
        void Step(string name, Func<string> action)
        {
            try { Add("PASS  " + name + " -> " + action()); }
            catch (Exception e) { Add("FAIL  " + name + " -> " + e.Message); failed = true; }
        }

        void RunAll()
        {
            failed = false; Add("---- S1 run " + DateTime.Now.ToString("s") + " ----");
            Add("device: " + SystemInfo.deviceModel + " | Android/OS: " + SystemInfo.operatingSystem + " | RAM " + SystemInfo.systemMemorySize + " MB | GPU " + SystemInfo.graphicsDeviceName);
            Step("HELLO", () => { var h = bridge.Hello(); return "engine " + h.engineVersion + ", schema " + h.snapshotSchema + ", day " + h.day; });
            Step("GET_SNAPSHOT", () => { var s = bridge.Snapshot(); return "wallet " + s.wallet + ", level " + s.level + ", films " + (s.films?.Length ?? 0); });
            Step("CREATE_FILM idempotent replay", () =>
            {
                var id = BridgeProtocol.NewRequestId();
                var a = bridge.CreateFilm("spike-film", "Spike Film", "ACTION", 40000000, 7, id);
                var b = bridge.CreateFilm("spike-film", "Spike Film", "ACTION", 40000000, 7, id);     // same requestId: must be a replay, not a second film
                var films = bridge.Snapshot().films;
                var count = 0; foreach (var f in films) if (f.id == "spike-film") count++;
                if (count != 1) throw new Exception("expected exactly 1 spike-film, found " + count);
                return "film " + a.film.id + " state " + a.film.state + " (replay ok)";
            });
            Step("CAST_QUERY", () => { var c = bridge.CastQuery("DIRECTOR", 3, "rate"); return c.total + " directors, cheapest " + c.candidates[0].name; });
            Step("error mapping", () => { try { bridge.Call<Envelope>("LOCK_FINAL_CUT", "\"filmId\":\"spike-film\""); throw new Exception("expected RULE_VIOLATION"); } catch (BridgeException e) when (e.Code == "RULE_VIOLATION") { return "RULE_VIOLATION ok"; } });
#if UNITY_ANDROID && !UNITY_EDITOR
            Step("open native screen", () => { ((AndroidGameBridge)bridge.Transport).OpenNative("DATA_HUB", "{}"); return "launched DataHubActivity (press 'Back to Studio' to return)"; });
#endif
            Add(failed ? "S1 RESULT: FAIL" : "S1 RESULT: PASS");
            try { File.WriteAllText(Path.Combine(Application.persistentDataPath, "spike-s1.txt"), log.ToString()); Add("saved " + Path.Combine(Application.persistentDataPath, "spike-s1.txt")); } catch (Exception e) { Add("could not save: " + e.Message); }
        }

        void OnGUI()
        {
            var scale = Mathf.Max(1f, Screen.dpi / 160f); GUI.matrix = Matrix4x4.Scale(new Vector3(scale, scale, 1));
            var w = Screen.width / scale; var h = Screen.height / scale;
            GUILayout.BeginArea(new Rect(10, 10, w - 20, h - 20));
            GUILayout.Label("HitandFut — Spike S1 (bridge round trip)");
            GUILayout.BeginHorizontal();
            if (bridge != null && GUILayout.Button("RUN S1", GUILayout.Height(48))) RunAll();
            if (bridge != null && GUILayout.Button("HELLO", GUILayout.Height(48))) Step("HELLO", () => bridge.Hello().engineVersion);
            if (bridge != null && GUILayout.Button("Snapshot", GUILayout.Height(48))) Step("GET_SNAPSHOT", () => "wallet " + bridge.Snapshot().wallet);
            if (GUILayout.Button("Clear", GUILayout.Height(48))) log.Clear();
            GUILayout.EndHorizontal();
            scroll = GUILayout.BeginScrollView(scroll); GUILayout.Label(log.ToString()); GUILayout.EndScrollView();
            GUILayout.EndArea();
        }
    }
}
