namespace HitandFut.Bridge
{
    /// <summary>Transport to the Kotlin game core: one JSON request in, one JSON response out. Never computes game rules itself.</summary>
    public interface IGameBridge
    {
        string Name { get; }
        string Send(string requestJson);
    }
}
