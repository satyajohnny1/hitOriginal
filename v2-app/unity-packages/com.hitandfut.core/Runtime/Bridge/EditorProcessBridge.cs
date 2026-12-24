#if !(UNITY_ANDROID && !UNITY_EDITOR)
using System;
using System.Diagnostics;
using System.IO;
using UnityEngine;
using Debug = UnityEngine.Debug;

namespace HitandFut.Bridge
{
    /// <summary>
    /// Editor/desktop transport: starts the Kotlin core as a local `java` process (StdioMain) and exchanges one JSON line per request.
    /// Build it first with  tools/build-android-plugin.sh  (also runs  gradle :bridge:installDist ). Requires a JDK 17+ on PATH or JAVA_HOME.
    /// </summary>
    public class EditorProcessBridge : IGameBridge, IDisposable
    {
        Process process;
        readonly object gate = new object();
        public string Name => "editor-process";

        public EditorProcessBridge(string contentDirOverride = null)
        {
            var repo = FindV2AppRoot();
            var lib = Path.Combine(repo, "android-core", "bridge", "build", "install", "bridge", "lib");
            if (!Directory.Exists(lib)) throw new BridgeException("NOT_INITIALISED", "Kotlin core not built. Run v2-app/tools/build-android-plugin.sh (or: cd android-core && ./gradlew :bridge:installDist). Missing: " + lib);
            var content = contentDirOverride ?? Path.Combine(repo, "content");
            var save = Path.Combine(Application.persistentDataPath, "editor-core");
            var java = Environment.GetEnvironmentVariable("JAVA_HOME") is string jh && jh.Length > 0 ? Path.Combine(jh, "bin", "java") : "java";
            var psi = new ProcessStartInfo(java, "-cp \"" + Path.Combine(lib, "*") + "\" com.hitandfut.producer.bridge.StdioMainKt \"" + content + "\" \"" + save + "\"")
            { UseShellExecute = false, RedirectStandardInput = true, RedirectStandardOutput = true, RedirectStandardError = true, CreateNoWindow = true };
            process = Process.Start(psi);
            process.ErrorDataReceived += (_, e) => { if (!string.IsNullOrEmpty(e.Data)) Debug.LogWarning("[core] " + e.Data); };
            process.BeginErrorReadLine();
        }

        public string Send(string requestJson)
        {
            lock (gate)
            {
                if (process == null || process.HasExited) throw new BridgeException("NOT_INITIALISED", "Kotlin core process is not running");
                process.StandardInput.WriteLine(requestJson); process.StandardInput.Flush();
                return process.StandardOutput.ReadLine();
            }
        }

        public void Dispose() { try { if (process != null && !process.HasExited) { process.StandardInput.Close(); if (!process.WaitForExit(500)) process.Kill(); } } catch { } process = null; }

        /// <summary>The Unity project lives in v2-app/unity-project, so v2-app is one level above the project folder.</summary>
        public static string FindV2AppRoot()
        {
            var dir = new DirectoryInfo(Directory.GetCurrentDirectory());                    // project root in the Editor
            for (var d = dir; d != null; d = d.Parent) if (Directory.Exists(Path.Combine(d.FullName, "android-core")) && Directory.Exists(Path.Combine(d.FullName, "content"))) return d.FullName;
            throw new BridgeException("NOT_INITIALISED", "Could not find v2-app (android-core + content) above " + dir.FullName);
        }
    }
}
#endif
