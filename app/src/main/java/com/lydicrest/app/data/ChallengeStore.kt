package com.lydicrest.app.data

import androidx.room.*
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName="challenges")
data class ChallengeRow(@PrimaryKey val id:String,val payload:String)

@Dao interface ChallengeDao {
    @Query("SELECT * FROM challenges ORDER BY rowid") fun watch():Flow<List<ChallengeRow>>
    @Query("SELECT * FROM challenges ORDER BY rowid") suspend fun all():List<ChallengeRow>
    @Query("SELECT * FROM challenges WHERE id=:id") suspend fun get(id:String):ChallengeRow?
    @Query("DELETE FROM challenges WHERE id=:id") suspend fun remove(id:String)
    @Query("DELETE FROM challenges") suspend fun clear()
    @Upsert suspend fun save(row:ChallengeRow)
}

fun Challenge.json() = JSONObject().apply {
    put("id",id);put("name",name);put("kind",kind.name);put("start",start.toString());put("end",end?.toString())
    put("unit",unit);put("amount",amount);put("interval",interval);put("weekdays",weekdays)
    put("increment",increment);put("every",every);put("cap",cap);put("byCompletion",byCompletion);put("reminder",reminder);put("quick",quick)
    put("pauses",JSONArray().apply { pauses.forEach { (a,b) -> put(JSONObject().put("from",a.toString()).put("to",b?.toString())) } })
    put("logs",JSONArray().apply { logs.forEach { put(JSONObject().put("day",it.day.toString()).put("amount",it.amount)
        .put("stamp",it.stamp).put("id",it.id)) } })
}

fun Challenge.row() = ChallengeRow(id,json().toString())
fun ChallengeRow.read() = readChallenge(JSONObject(payload))
private fun JSONObject.date(key:String) = if(isNull(key)) null else LocalDate.parse(getString(key))
private fun <T> JSONObject.list(key:String,block:(JSONObject)->T):List<T> =
    getJSONArray(key).let { a -> List(a.length()) { block(a.getJSONObject(it)) } }
fun readChallenge(o:JSONObject) = with(o) {
    Challenge(getString("id"),getString("name"),GoalKind.valueOf(getString("kind")),date("start")!!,date("end"),
        getString("unit"),getInt("amount"),getInt("interval"),getInt("weekdays"),getInt("increment"),
        getInt("every"),getInt("cap"),getBoolean("byCompletion"),getInt("reminder"),optInt("quick",5),
        list("pauses") { it.date("from")!! to it.date("to") },
        list("logs") { CheckIn(it.date("day")!!,it.getInt("amount"),it.getLong("stamp"),it.getString("id")) })
}
