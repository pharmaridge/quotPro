// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

    @Transaction
    @Query("SELECT * FROM projects WHERE ownerUserId = :ownerUserId ORDER BY updatedAt DESC")
    fun observeProjectsForUser(ownerUserId: String): Flow<List<ProjectWithQuotations>>

    @Transaction
    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    fun observeProjectById(projectId: Long): Flow<ProjectWithQuotations?>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectByIdOnce(projectId: Long): ProjectEntity?

    @Query(
        """
        SELECT * FROM projects
        WHERE ownerUserId = :ownerUserId
          AND LOWER(TRIM(title)) = LOWER(TRIM(:title))
        LIMIT 1
        """
    )
    suspend fun findProjectByTitle(ownerUserId: String, title: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("UPDATE projects SET status = :status, updatedAt = :updatedAt WHERE id = :projectId")
    suspend fun updateProjectStatus(projectId: Long, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)
}
