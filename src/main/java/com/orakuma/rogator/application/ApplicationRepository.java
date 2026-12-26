package com.orakuma.rogator.application;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends CrudRepository<ApplicationEntity, Long> {
  List<ApplicationEntity> findByEmail(String email);

  @Query("select a from ApplicationEntity a where a.email = :email and a.status = :status")
  List<ApplicationEntity> findByEmailAndStatus(
      @Param("email") String email, @Param("status") String status);

  @Query(
"""
    select a from ApplicationEntity a
    where
        (a.requestedToUnitId = :unitId)
        and
        ((a.assigneeId = :employeeId and a.status = :processing)
        or
        (a.assigneeId is null and a.status = :created))
    order by a.created asc
""")
  List<ApplicationEntity> findRelevantApplications(
      @Param("employeeId") String employeeId,
      @Param("unitId") Long unitId,
      @Param("processing") ApplicationStatus processing,
      @Param("created") ApplicationStatus created);

  @Query(
      """
          select a from ApplicationEntity a
          where a.requestedToUnitId = :unitId
            and a.assigneeId = :employeeId
            and a.status = :status
          order by a.created desc
      """)
  List<ApplicationEntity> findRecentByUnitAndAssigneeAndStatus(
      @Param("employeeId") String employeeId,
      @Param("unitId") Long unitId,
      @Param("status") ApplicationStatus status,
      Limit limit);

  @Query("select a from ApplicationEntity a where a.publicId = :publicId")
  Optional<ApplicationEntity> findByPublicId(@Param("publicId") String publicId);

  void deleteByPublicId(String publicId);

  @Query(
      """
                select a from ApplicationEntity  a
                where a.requestorId = :requestorId
                and a.status in :statuses
        """)
  List<ApplicationEntity> findByRequestorIdAndStatus(
      @Param("requestorId") String requestorId,
      @Param("statuses") List<ApplicationStatus> statuses);

  @Query(
      """
          select a from ApplicationEntity a
          where a.requestorId = :requestorId
            and a.status = :status
          order by a.created desc
      """)
  List<ApplicationEntity> findLatestByRequestorIdAndStatus(
      @Param("requestorId") String requestorId,
      @Param("status") ApplicationStatus status,
      Limit limit);

  /**
   * Assigns a waiting application in one statement (compare-and-set), so two employees taking it
   * at the same time cannot both succeed. Returns 0 when it is no longer unassigned and waiting.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
          update ApplicationEntity a
          set a.assigneeId = :employeeId, a.status = :processing
          where a.publicId = :publicId and a.assigneeId is null and a.status = :waiting
      """)
  int assignIfUnassigned(
      @Param("publicId") String publicId,
      @Param("employeeId") String employeeId,
      @Param("waiting") ApplicationStatus waiting,
      @Param("processing") ApplicationStatus processing);

  /** Puts an application back in the queue, only if this employee is processing it. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
          update ApplicationEntity a
          set a.assigneeId = null, a.status = :waiting
          where a.publicId = :publicId and a.assigneeId = :employeeId and a.status = :processing
      """)
  int unassignIfAssignedTo(
      @Param("publicId") String publicId,
      @Param("employeeId") String employeeId,
      @Param("processing") ApplicationStatus processing,
      @Param("waiting") ApplicationStatus waiting);

  /** Finishes an application only if it is PROCESSING and assigned to this employee. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
          update ApplicationEntity a
          set a.status = :done
          where a.id = :id and a.assigneeId = :employeeId and a.status = :processing
      """)
  int finishIfAssignedTo(
      @Param("id") Long id,
      @Param("employeeId") String employeeId,
      @Param("processing") ApplicationStatus processing,
      @Param("done") ApplicationStatus done);

  @Modifying
  @Query("""
           update ApplicationEntity app
           set app.status = :newStatus
           where app.status = :currentStatus
           and app.created < :cutoffTime
          """)
  int updateStatusForExpiredApplications(
      @Param("currentStatus") ApplicationStatus currentStatus,
      @Param("newStatus") ApplicationStatus newStatus,
      @Param("cutoffTime") LocalDateTime cutoffTime);
}