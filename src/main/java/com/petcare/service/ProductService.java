package com.petcare.service;
import com.petcare.domain.*;
import com.petcare.domain.factory.ProductFactory;
import com.petcare.dto.*;
import com.petcare.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Service @RequiredArgsConstructor @Transactional public class ProductService  {
    private final ProductRepository repository;
    private final ProductFactory factory;
    private final CommerceLocks locks;
    private final ProductDeletionPolicy deletionPolicy;
    private final com.petcare.repository.AppointmentServiceRepository appointmentServices;
    private final java.time.Clock clock;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ProductService.class);
    public Page<ProductView> search(String group,String q,int page,boolean descending,boolean staff) {
        return search(group, q, page, descending, staff ? ProductVisibility.ALL : ProductVisibility.ACTIVE);
    }
    public Page<ProductView> searchManagement(String group, String q, int page, boolean descending, String status) {
        requireStaff();
        return search(group, q, page, descending, ProductVisibility.parse(status));
    }
    private Page<ProductView> search(String group, String q, int page, boolean descending, ProductVisibility visibility) {
        var rows = repository.searchPage(q.toLowerCase(Locale.ROOT).strip(), group, visibility.getActive(), descending, PageRequest.of(page, 12));
        if (!rows.isEmpty()) repository.fetchPackageCoverage(rows.stream().map(Product::getId).toList());
        return rows.map(ProductView::summary);
    }

    public Product get(Long id) {
        return repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy sản phẩm."));
    }
    public ProductView detail(Long id) {
        var p=get(id);
        if(!p.isActive())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy sản phẩm.");
        return ProductView.from(p);
    }
    public ProductView managementDetail(Long id) { requireStaff(); return ProductView.from(get(id)); }
    public ProductView deletionConfirmation(Long id) { requireAdmin(); return ProductView.from(get(id)); }
    public long hiddenCount() { requireStaff(); return repository.countByActive(false); }
    public void save(Long id,ProductForm f) {
        if(id==null) {
            var p = factory.create(f);
            configureServices(p, f);
            repository.save(p);
            return;
        }
        get(id);
        var relatedIds = new ArrayList<Long>();
        relatedIds.add(id);
        if (f.getCoveredServiceIds() != null) relatedIds.addAll(f.getCoveredServiceIds());
        lockServices(relatedIds);
        var p=locks.lock(Product.class,id);
        if(!Objects.equals(f.getVersion(),p.getVersion()))throw new ProductVersionConflictException();
        if(p.getType()!=f.getType())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Không thể đổi loại sản phẩm.");
        p.updateCatalog(f);
        configureServices(p, f);
    }
    public ProductForm form(Long id) { return get(id).toForm(); }
    public List<AppointmentServiceView> bookableServices() {
        return appointmentServices.findBookable().stream().map(AppointmentServiceView::from).toList();
    }
    /** Khóa theo thứ tự ID, dùng chung với xóa để không tạo tham chiếu tới sản phẩm vừa bị xóa. */
    private void lockServices(Collection<Long> ids) {
        ids.stream().distinct().sorted(Comparator.nullsFirst(Comparator.naturalOrder())).forEach(id -> {
            if (id == null || id <= 0) throw new com.petcare.domain.appointment.AppointmentException("Dịch vụ áp dụng không hợp lệ.");
            try { locks.lock(Product.class, id); }
            catch (com.petcare.domain.purchase.PurchaseException ex) {
                throw new com.petcare.domain.appointment.AppointmentException("Dịch vụ áp dụng không tồn tại. Vui lòng chọn lại.");
            }
        });
    }
    private void configureServices(Product product, ProductForm form) {
        var ids = form.getCoveredServiceIds() == null ? List.<Long>of() : form.getCoveredServiceIds();
        lockServices(ids);
        var selected = ids.stream().distinct().map(id -> {
            if (id == null || id <= 0) throw new com.petcare.domain.appointment.AppointmentException("Dịch vụ áp dụng không hợp lệ.");
            return repository.findById(id).orElseThrow(() ->
                new com.petcare.domain.appointment.AppointmentException("Dịch vụ áp dụng không tồn tại. Vui lòng chọn lại."));
        })
            .map(com.petcare.domain.appointment.AppointmentServices::require).toList();
        product.configureCoveredServices(selected);
    }
    /**
     * Ẩn/hiện không sửa tồn kho, trạng thái thú cưng, đơn hoặc quyền lợi đã cấp.
     * Đọc trạng thái dưới khóa chung với checkout/đặt lịch/xóa trước khi kiểm tra version.
     * Cùng trạng thái là thao tác lặp thành công dù version cũ, không ghi và không tăng version.
     * Chỉ khi cần đổi trạng thái, @Version mới từ chối form cũ. Sửa và xóa giữ quy tắc riêng.
     */
    public String hide(Long id, long version) { return changeVisibility(id, version, false); }
    public String show(Long id, long version) { return changeVisibility(id, version, true); }
    private String changeVisibility(Long id, long version, boolean active) {
        requireStaff();
        var product = lockedProduct(id);
        if (product.isActive() == active) return active ? "Sản phẩm đang được hiển thị" : "Sản phẩm đã được ẩn rồi";
        checkVersion(product, version);
        if (active) product.show(); else product.hide();
        repository.flush();
        return (active ? "Đã hiển thị lại sản phẩm " : "Đã ẩn sản phẩm ") + product.getName() + ".";
    }
    /** Kiểm tra và xóa trong một giao dịch; FK là hàng rào cuối cho các bên ghi ngoài ứng dụng. */
    public void delete(Long id, long version) {
        var actor = requireAdmin();
        var product = lockedProduct(id);
        checkVersion(product, version);
        deletionPolicy.requireDeletable(product);
        try {
            repository.delete(product);
            repository.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new ProductDeletionException("vừa phát sinh tham chiếu, vui lòng tải lại trang");
        }
        var deletedAt = java.time.Instant.now(clock);
        // Chỉ ghi sau commit để không báo xóa thành công khi giao dịch ngoài bị rollback.
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
            new org.springframework.transaction.support.TransactionSynchronization() {
                @Override public void afterCommit() { LOG.info("Xóa sản phẩm: actor={}, productId={}, time={}", actor, id, deletedAt); }
            });
    }
    private Product lockedProduct(Long id) {
        get(id);
        try { return locks.lock(Product.class, id); }
        catch (com.petcare.domain.purchase.PurchaseException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm.");
        }
    }
    private void checkVersion(Product product, long version) {
        if (product.getVersion() != version) throw new ProductVersionConflictException();
    }
    private String requireAdmin() { return requireRoles("ROLE_ADMIN"); }
    private void requireStaff() { requireRoles("ROLE_ADMIN", "ROLE_STAFF"); }
    private String requireRoles(String... roles) {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getAuthorities().stream()
                .noneMatch(a -> Arrays.asList(roles).contains(a.getAuthority())))
            throw new org.springframework.security.access.AccessDeniedException("Bạn không có quyền quản lý sản phẩm.");
        return auth.getName();
    }
}
