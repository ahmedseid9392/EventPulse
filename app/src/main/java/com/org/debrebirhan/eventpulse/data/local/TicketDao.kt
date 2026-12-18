package com.org.debrebirhan.eventpulse.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TicketDao {

    @Query("SELECT * FROM tickets WHERE userId = :userId ORDER BY bookingDate DESC")
    fun getTicketsByUserIdFlow(userId: String): Flow<List<TicketEntity>>

    @Query("SELECT * FROM tickets WHERE userId = :userId ORDER BY bookingDate DESC")
    suspend fun getTicketsByUserId(userId: String): List<TicketEntity>

    @Query("SELECT * FROM tickets WHERE bookingId = :bookingId LIMIT 1")
    suspend fun getTicketById(bookingId: String): TicketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTickets(tickets: List<TicketEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: TicketEntity)

    @Query("DELETE FROM tickets WHERE bookingId = :bookingId")
    suspend fun deleteTicketById(bookingId: String)

    @Query("DELETE FROM tickets WHERE userId = :userId")
    suspend fun clearTicketsForUser(userId: String)

    // Event Summaries
    @Query("SELECT * FROM event_summaries ORDER BY lastSyncedAt DESC")
    fun getAllEventSummariesFlow(): Flow<List<EventSummaryEntity>>

    @Query("SELECT * FROM event_summaries ORDER BY lastSyncedAt DESC")
    suspend fun getAllEventSummaries(): List<EventSummaryEntity>

    @Query("SELECT * FROM event_summaries WHERE id = :eventId LIMIT 1")
    suspend fun getEventSummaryById(eventId: String): EventSummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEventSummaries(summaries: List<EventSummaryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEventSummary(summary: EventSummaryEntity)
}
