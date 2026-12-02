package com.petcare.repository;
import com.petcare.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
public interface UserRepository extends JpaRepository<User,Long> {
 Optional<User> findByEmail(String email);
 boolean existsByEmail(String email);
 java.util.List<User> findByRoleOrderByIdAsc(com.petcare.domain.Role role);

 /** Chỉ ghi trường hồ sơ; so sánh phiên bản và ghi diễn ra trong cùng một lệnh SQL nguyên tử. */
 @Modifying(clearAutomatically = true, flushAutomatically = true)
 @Query("""
     update User u set u.fullName = :fullName, u.phone = :phone,
         u.street = :street, u.ward = :ward, u.district = :district, u.city = :city,
         u.profileRevision = coalesce(u.profileRevision, 0) + 1
     where u.id = :id and coalesce(u.profileRevision, 0) = :revision
     """)
 int updateProfile(Long id, long revision, String fullName, String phone, String street, String ward, String district, String city);

 interface CustomerSummary {
     Long getId(); String getFullName(); String getEmail(); String getPhone(); Long getTotalPoints();
 }
 /** Projection và count riêng: không tải entity, không khóa ghi và không sinh N+1. */
 @Query(value = """
     select u.id as id, u.fullName as fullName, u.email as email, u.phone as phone,
            coalesce(a.totalPoints, 0) as totalPoints
     from User u left join LoyaltyAccount a on a.customer = u
     where u.role = com.petcare.domain.Role.CUSTOMER
       and (lower(u.fullName) like :pattern escape '!' or lower(u.email) like :pattern escape '!'
            or u.phone like :pattern escape '!')
     order by u.id
     """, countQuery = """
     select count(u) from User u where u.role = com.petcare.domain.Role.CUSTOMER
       and (lower(u.fullName) like :pattern escape '!' or lower(u.email) like :pattern escape '!'
            or u.phone like :pattern escape '!')
     """)
 Page<CustomerSummary> searchCustomers(String pattern, Pageable pageable);
}
