using System;

namespace HitandFut.Bridge
{
    // Unity's JsonUtility ignores unknown fields and cannot read dynamic-key objects (e.g. film.takes) — those fields are intentionally not mapped here.
    [Serializable] public class Envelope { public int protocolVersion; public string type; public string requestId; public bool ok; public string failedType; public string code; public string message; }

    [Serializable] public class HelloResponse : Envelope { public string engineVersion; public int snapshotSchema; public int day; }

    [Serializable] public class FilmView
    {
        public string id, title, genre, state, verdict;
        public long budget, castCost, spend, profit;
        public int[] stagesPrinted;
        public double finalRate, buzz;
        public int relCentres, releaseDay, releasedDay, centresFinal;
    }

    [Serializable] public class SnapshotResponse : Envelope
    {
        public int day, level, xp, productionSlots;
        public long wallet;
        public FilmView[] films;
    }

    [Serializable] public class Candidate { public string id, name, grade; public long rate, pl; public double rating; public int films, bookedUntilDay; public bool available; }
    [Serializable] public class CastQueryResponse : Envelope { public string role; public int total; public Candidate[] candidates; }
    [Serializable] public class FilmResponse : Envelope { public FilmView film; }
    [Serializable] public class TakeResponse : Envelope { public double rating, best; public long cost, wallet; public FilmView film; }
}
