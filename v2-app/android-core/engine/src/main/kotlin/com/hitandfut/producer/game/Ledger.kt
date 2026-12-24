package com.hitandfut.producer.game

enum class TxType { STARTING_FUND, CAST, SHOOT, POST, PROMO, CENTRES, COLLECT, RIGHTS_MUSIC, RIGHTS_TV, REWARD, UPGRADE }

data class LedgerEntry(val id: String, val day: Int, val type: TxType, val amount: Long, val movieId: String? = null)

class InsufficientFunds(val needed: Long, val available: Long) : IllegalStateException("need $needed, have $available")

/** Append-only money log. Balance is always the sum of entries; ids make every posting idempotent. */
class Ledger(initial: List<LedgerEntry> = emptyList()) {
    private val list = ArrayList<LedgerEntry>()
    private val ids = HashSet<String>()
    var balance: Long = 0; private set
    val entries: List<LedgerEntry> get() = list
    init { initial.forEach { post(it) } }

    fun has(id: String) = id in ids

    /** @return true if posted, false if the id was already present (duplicate callbacks never double-charge). */
    fun post(e: LedgerEntry): Boolean {
        if (!ids.add(e.id)) return false
        if (e.amount < 0 && balance + e.amount < 0) { ids.remove(e.id); throw InsufficientFunds(-e.amount, balance) }
        list += e; balance += e.amount
        return true
    }

    fun sumFor(movieId: String): Long = list.filter { it.movieId == movieId }.sumOf { it.amount }
    fun sumFor(movieId: String, type: TxType): Long = list.filter { it.movieId == movieId && it.type == type }.sumOf { it.amount }
}
