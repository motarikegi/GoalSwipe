package com.motarikegi.goalswipe.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motarikegi.goalswipe.data.entity.RoleValueXrefEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoleValueXrefDao {
    @Query("SELECT * FROM role_value_xref")
    fun observeAll(): Flow<List<RoleValueXrefEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(xref: RoleValueXrefEntity)

    @Query("DELETE FROM role_value_xref WHERE role_id = :roleId")
    suspend fun deleteByRole(roleId: Long)
}
