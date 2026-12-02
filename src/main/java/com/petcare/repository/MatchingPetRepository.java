package com.petcare.repository;

import com.petcare.domain.Pet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface MatchingPetRepository extends JpaRepository<Pet, Long> {
    /** Giữ khóa tới khi lưu quiz vì bản chụp petId không có khóa ngoại. */
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pet p join fetch p.profile where p.active = true and p.status = com.petcare.domain.PetStatus.AVAILABLE order by p.id")
    List<Pet> findCandidates();
    /** Đọc gộp trạng thái bán của các mã trong bản chụp, không tải từng sản phẩm. */
    @Query("select p.id from Pet p where p.id in :ids and p.active = true and p.status = com.petcare.domain.PetStatus.AVAILABLE")
    List<Long> findAvailableIds(Collection<Long> ids);
    Optional<Pet> findByProfileSeedKey(String seedKey);
}
