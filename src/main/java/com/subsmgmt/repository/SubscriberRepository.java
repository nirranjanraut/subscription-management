package com.subsmgmt.repository;

import com.subsmgmt.entity.Subscriber;
import com.subsmgmt.entity.Subscriber.SubscriptionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriberRepository extends JpaRepository<Subscriber, Long> {

    // Phone number lookup
    Optional<Subscriber> findFirstByPhoneNumberOrderByCreatedAtDesc(String phoneNumber);

    List<Subscriber> findByPhoneNumber(String phoneNumber);

    // Active subscribers sorted by nearest expiry
    Page<Subscriber> findByStatusOrderByExpiryDateAsc(SubscriptionStatus status, Pageable pageable);

    // Expiring today
    List<Subscriber> findByExpiryDateAndStatus(LocalDate date, SubscriptionStatus status);

    // Expiring within N days
    @Query("SELECT s FROM Subscriber s WHERE s.status = :status AND s.expiryDate BETWEEN :from AND :to ORDER BY s.expiryDate ASC")
    List<Subscriber> findExpiringBetween(@Param("status") SubscriptionStatus status,
                                          @Param("from") LocalDate from,
                                          @Param("to") LocalDate to);

    // Batch job: mark expired subscribers as inactive
    @Query("SELECT s FROM Subscriber s WHERE s.status = 'ACTIVE' AND s.expiryDate < :today")
    List<Subscriber> findExpiredActiveSubscribers(@Param("today") LocalDate today);

    @Modifying
    @Query("UPDATE Subscriber s SET s.status = 'INACTIVE' WHERE s.status = 'ACTIVE' AND s.expiryDate < :today")
    int markExpiredAsInactive(@Param("today") LocalDate today);

    // Dashboard stats
    long countByStatus(SubscriptionStatus status);

    // Per month subscribers
    @Query("""
        SELECT EXTRACT(YEAR FROM s.enrollmentDate) AS yr,
               EXTRACT(MONTH FROM s.enrollmentDate) AS mo,
               COUNT(s) AS cnt
        FROM Subscriber s
        WHERE s.enrollmentDate BETWEEN :from AND :to
        GROUP BY yr, mo
        ORDER BY yr, mo
    """)
    List<Object[]> countByMonth(@Param("from") LocalDate from, @Param("to") LocalDate to);

    // Revenue in date range
    @Query("SELECT COALESCE(SUM(s.amountPaid), 0) FROM Subscriber s WHERE s.enrollmentDate BETWEEN :from AND :to")
    BigDecimal sumRevenueBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    // Revenue per month
    @Query("""
        SELECT EXTRACT(YEAR FROM s.enrollmentDate) AS yr,
               EXTRACT(MONTH FROM s.enrollmentDate) AS mo,
               COALESCE(SUM(s.amountPaid), 0) AS revenue
        FROM Subscriber s
        WHERE s.enrollmentDate BETWEEN :from AND :to
        GROUP BY yr, mo
        ORDER BY yr, mo
    """)
    List<Object[]> revenueByMonth(@Param("from") LocalDate from, @Param("to") LocalDate to);

    // Status counts for report
    @Query("SELECT s.status, COUNT(s) FROM Subscriber s GROUP BY s.status")
    List<Object[]> countGroupByStatus();
}
