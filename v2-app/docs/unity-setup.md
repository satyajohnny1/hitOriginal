# Unity setup (Phase 5) — what you do, in order

> Everything below was written but **could not be compiled/tested by Claude** (Unity is not installed on the build machine). Tell Claude what fails and it will fix it.

1. **Install** Unity Hub → install **Unity 6 LTS (6000.0.x)** with the modules **Android Build Support** (incl. OpenJDK + Android SDK & NDK Tools). (You may point Unity at the existing Android Studio SDK instead.)
2. **Create the project:** Hub ▸ New project ▸ template **Universal 3D** ▸ Location `…/hitOriginal/v2-app` ▸ Name **`unity-project`**. (The folder must not exist beforehand — it doesn't.)
3. **Link our package** (Unity can stay closed):  
   `python3 v2-app/tools/add-unity-package.py`
4. **Build the Kotlin pieces** Unity needs:  
   `v2-app/tools/build-android-plugin.sh`   (creates the AAR + jars in the package and the desktop core for Editor play mode; needs JDK 17+ and the Android SDK)
5. **Open the project.** Let it import. Menu **HitandFut ▸ Configure Android Player Settings**, then File ▸ Build Profiles ▸ switch to **Android**.
6. **Run the tests:** Window ▸ General ▸ Test Runner ▸ EditMode ▸ Run All (`BridgeProtocolTests`). The live test is skipped if step 4 was not done.
7. Continue with `docs/spikes.md` (S1 then S2).

## If something fails
| Symptom | Likely cause / fix |
|---|---|
| Compile errors in the package | Send the Console text to Claude (these files were never compiled). |
| `Duplicate class kotlin.…` when building for Android | Unity already bundles Kotlin: delete `kotlin-stdlib-2.0.21.jar` and `annotations-13.0.jar` from `Plugins/Android` and rebuild. |
| `Could not find com.unity3d.player…` / activity not found | Make sure *Application Entry Point* is **Activity** (the setup menu sets it). |
| EditorProcessBridge: "Kotlin core not built" | Run step 4. |
| EditorProcessBridge: `java` not found | Set `JAVA_HOME` before starting Unity Hub, or put a JDK 17+ on PATH. |
