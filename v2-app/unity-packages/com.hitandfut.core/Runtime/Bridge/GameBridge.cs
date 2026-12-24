using UnityEngine;

namespace HitandFut.Bridge
{
    /// <summary>Typed convenience layer over an <see cref="IGameBridge"/>. Throws <see cref="BridgeException"/> on ERROR responses.</summary>
    public class GameBridge
    {
        public IGameBridge Transport { get; }
        public GameBridge(IGameBridge transport) { Transport = transport; }

        /// <summary>Android device -> JNI bridge; Editor/desktop -> local Kotlin process (real rules, no phone needed).</summary>
        public static GameBridge CreateDefault(string contentDirOverride = null)
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            return new GameBridge(new AndroidGameBridge());
#else
            return new GameBridge(new EditorProcessBridge(contentDirOverride));
#endif
        }

        public string Raw(string type, string fieldsJson = null, string requestId = null)
        {
            var id = requestId ?? BridgeProtocol.NewRequestId();
            return Transport.Send(BridgeProtocol.BuildRequest(type, id, fieldsJson));
        }

        public T Call<T>(string type, string fieldsJson = null, string requestId = null) where T : Envelope
        {
            var json = Raw(type, fieldsJson, requestId);
            var env = JsonUtility.FromJson<Envelope>(json);
            if (env == null) throw new BridgeException("BAD_RESPONSE", "empty or invalid response: " + json);
            if (!env.ok) throw new BridgeException(env.code ?? "UNKNOWN", env.message ?? json);
            return JsonUtility.FromJson<T>(json);
        }

        public HelloResponse Hello() => Call<HelloResponse>("HELLO");
        public SnapshotResponse Snapshot() => Call<SnapshotResponse>("GET_SNAPSHOT");
        public FilmResponse CreateFilm(string id, string title, string genre, long budget, long seed, string requestId = null) =>
            Call<FilmResponse>("CREATE_FILM", "\"filmId\":" + BridgeProtocol.Quote(id) + ",\"title\":" + BridgeProtocol.Quote(title) + ",\"genre\":" + BridgeProtocol.Quote(genre) + ",\"budget\":" + budget + ",\"seed\":" + seed, requestId);
        public CastQueryResponse CastQuery(string role, int limit = 20, string sort = "rating") =>
            Call<CastQueryResponse>("CAST_QUERY", "\"role\":" + BridgeProtocol.Quote(role) + ",\"limit\":" + limit + ",\"sort\":" + BridgeProtocol.Quote(sort));
        public TakeResponse ClassicTake(string filmId, int stage, char attempt) =>
            Call<TakeResponse>("RECORD_CLASSIC_TAKE", "\"filmId\":" + BridgeProtocol.Quote(filmId) + ",\"stage\":" + stage + ",\"attempt\":\"" + attempt + "\"");
    }
}
