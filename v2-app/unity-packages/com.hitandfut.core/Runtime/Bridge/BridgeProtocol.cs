using System;
using System.Threading;

namespace HitandFut.Bridge
{
    /// <summary>Protocol constants and request building. Mirrors docs/protocol/PROTOCOL.md (Kotlin side: GameCoreBridge).</summary>
    public static class BridgeProtocol
    {
        public const int Version = 2;
        static int counter;

        public static string NewRequestId() => "u" + Interlocked.Increment(ref counter) + "-" + Guid.NewGuid().ToString("N").Substring(0, 8);

        /// <param name="fieldsJson">extra top-level fields WITHOUT braces, e.g. "\"filmId\":\"m1\",\"stage\":1" (or null)</param>
        public static string BuildRequest(string type, string requestId, string fieldsJson = null)
        {
            var extra = string.IsNullOrEmpty(fieldsJson) ? "" : "," + fieldsJson;
            return "{\"protocolVersion\":" + Version + ",\"type\":\"" + type + "\",\"requestId\":\"" + requestId + "\"" + extra + "}";
        }

        public static string Quote(string s) => "\"" + (s ?? "").Replace("\\", "\\\\").Replace("\"", "\\\"") + "\"";
    }

    /// <summary>Thrown when Kotlin answers with type ERROR. <see cref="Code"/> is one of BAD_JSON, BAD_REQUEST, UNSUPPORTED_VERSION, UNKNOWN_TYPE, UNKNOWN_FILM,
    /// ROOM_NOT_AVAILABLE, RULE_VIOLATION, INSUFFICIENT_FUNDS, NOT_IMPLEMENTED, NOT_INITIALISED, INTERNAL.</summary>
    public class BridgeException : Exception
    {
        public string Code { get; }
        public BridgeException(string code, string message) : base(code + ": " + message) { Code = code; }
    }
}
