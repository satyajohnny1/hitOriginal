using System;
using System.Collections.Generic;
using System.Globalization;
using System.IO;
using System.Text;
using UnityEngine;
using UnityEngine.Profiling;

namespace HitandFut.Spikes
{
    /// <summary>
    /// Spike S2 probe: records frame times and memory for `durationSeconds`, shows a small overlay, and writes
    /// persistentDataPath/spike-s2-&lt;label&gt;.json (device, quality tier, avg/p95/p99 frame time, min FPS, memory). Send us that file.
    /// Pass criteria (Design §3.3, Medium tier): average ≥ 30 FPS, p95 frame time ≤ 40 ms, no memory growth.
    /// </summary>
    public class PerfProbe : MonoBehaviour
    {
        public string label = "medium";
        public float warmupSeconds = 3f, durationSeconds = 60f;
        public int targetFps = 30;
        readonly List<float> frames = new List<float>(4096);
        float t, fps; string status = "warming up"; bool done; long mem0;

        void Start() { Application.targetFrameRate = targetFps; QualitySettings.vSyncCount = 0; mem0 = Profiler.GetTotalAllocatedMemoryLong(); }

        void Update()
        {
            t += Time.unscaledDeltaTime; fps = Mathf.Lerp(fps, 1f / Mathf.Max(Time.unscaledDeltaTime, 1e-4f), 0.05f);
            if (done) return;
            if (t < warmupSeconds) return;
            frames.Add(Time.unscaledDeltaTime * 1000f); status = "recording " + (t - warmupSeconds).ToString("F0") + "/" + durationSeconds.ToString("F0") + " s";
            if (t - warmupSeconds >= durationSeconds) Finish();
        }

        static float Pct(List<float> sorted, double p) => sorted[Mathf.Clamp((int)(sorted.Count * p), 0, sorted.Count - 1)];

        void Finish()
        {
            done = true; status = "done";
            var s = new List<float>(frames); s.Sort(); var sum = 0f; foreach (var f in s) sum += f; var avgMs = sum / s.Count;
            var ci = CultureInfo.InvariantCulture; var sb = new StringBuilder("{");
            sb.Append("\"label\":\"" + label + "\",\"device\":\"" + SystemInfo.deviceModel + "\",\"os\":\"" + SystemInfo.operatingSystem + "\",\"gpu\":\"" + SystemInfo.graphicsDeviceName + "\",\"api\":\"" + SystemInfo.graphicsDeviceType + "\",");
            sb.Append("\"ramMB\":" + SystemInfo.systemMemorySize + ",\"vramMB\":" + SystemInfo.graphicsMemorySize + ",\"resolution\":\"" + Screen.width + "x" + Screen.height + "\",\"qualityLevel\":\"" + QualitySettings.names[QualitySettings.GetQualityLevel()] + "\",");
            sb.Append("\"frames\":" + s.Count + ",\"avgFps\":" + (1000f / avgMs).ToString("F1", ci) + ",\"avgMs\":" + avgMs.ToString("F2", ci) + ",\"p95Ms\":" + Pct(s, 0.95).ToString("F2", ci) + ",\"p99Ms\":" + Pct(s, 0.99).ToString("F2", ci) + ",\"worstMs\":" + s[s.Count - 1].ToString("F2", ci) + ",");
            sb.Append("\"allocatedMB\":" + (Profiler.GetTotalAllocatedMemoryLong() / 1048576f).ToString("F1", ci) + ",\"reservedMB\":" + (Profiler.GetTotalReservedMemoryLong() / 1048576f).ToString("F1", ci) + ",\"allocatedGrowthMB\":" + ((Profiler.GetTotalAllocatedMemoryLong() - mem0) / 1048576f).ToString("F1", ci) + ",");
            sb.Append("\"passMedium\":" + ((1000f / avgMs >= 29f && Pct(s, 0.95) <= 40f) ? "true" : "false") + "}");
            var path = Path.Combine(Application.persistentDataPath, "spike-s2-" + label + ".json");
            try { File.WriteAllText(path, sb.ToString()); status = "saved " + path; } catch (Exception e) { status = "save failed: " + e.Message; }
            Debug.Log("[S2] " + sb);
        }

        void OnGUI()
        {
            var scale = Mathf.Max(1f, Screen.dpi / 160f); GUI.matrix = Matrix4x4.Scale(new Vector3(scale, scale, 1));
            GUI.Label(new Rect(8, 6, 700, 70), "S2 " + label + " | " + fps.ToString("F0") + " FPS | alloc " + (Profiler.GetTotalAllocatedMemoryLong() / 1048576) + " MB | " + status);
        }
    }
}
