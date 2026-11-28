package com.mohdk.watched.data.local

/** Runs several writes as one database transaction. An interface so tests need no database. */
interface TransactionRunner {
    suspend fun run(block: suspend () -> Unit)
}
