package com.petcare.service;

import com.petcare.domain.Product;
import com.petcare.domain.ProductDeletionException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * Một nơi kiểm tra mọi tham chiếu đến sản phẩm trước khi xóa dưới khóa sản phẩm.
 * PetProfile, bảng kế thừa và các dòng dịch vụ do gói sở hữu được JPA xóa cùng chủ sở hữu;
 * các tham chiếu từ bên ngoài (kể cả petId trong bản chụp quiz không có FK) phải được giữ.
 * Hiện không có bảng giao dịch kho: lịch sử thay đổi kho nằm ở Order/OrderItem.
 * OwnedPet là hồ sơ độc lập, không lưu mã Pet sản phẩm. Xem docs/product-lifecycle.md.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class ProductDeletionPolicy {
    @PersistenceContext private EntityManager entityManager;
    private record Reference(String query, String reason) {}
    private static final List<Reference> REFERENCES = List.of(
        new Reference("select count(i) from OrderItem i where i.product.id = :id", "đã có trong đơn hàng / lịch sử kho"),
        new Reference("select count(i) from CartItem i where i.product.id = :id", "đang có trong giỏ hàng"),
        new Reference("select count(p) from MonthlyCarePackage p join p.coveredServices s where s.id = :id", "được gói chăm sóc áp dụng"),
        new Reference("select count(i) from OrderItem i where i.snapshotPackage.id = :id", "đã chụp quyền lợi gói trong đơn hàng"),
        new Reference("select count(i) from OrderItem i join i.snapshotServices s where s.id = :id", "đã chụp dịch vụ trong đơn hàng"),
        new Reference("select count(s) from Subscription s where s.carePackage.id = :id", "đã cấp gói đăng ký"),
        new Reference("select count(s) from Subscription s join s.coveredServices c where c.id = :id", "đã cấp quyền lợi dịch vụ"),
        new Reference("select count(a) from Appointment a where a.service.id = :id", "đã có lịch hẹn"),
        new Reference("select count(q) from QuizResult q join q.matches m where m.petId = :id", "đã có trong lịch sử quiz")
    );

    public void requireDeletable(Product product) {
        product.deletionProblem().ifPresent(reason -> { throw new ProductDeletionException(reason); });
        for (var reference : REFERENCES) {
            if (entityManager.createQuery(reference.query(), Long.class).setParameter("id", product.getId())
                    .getSingleResult() > 0) throw new ProductDeletionException(reference.reason());
        }
    }
}
