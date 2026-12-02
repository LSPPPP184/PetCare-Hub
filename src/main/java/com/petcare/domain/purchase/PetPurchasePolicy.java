package com.petcare.domain.purchase;

import com.petcare.domain.*;
import java.util.function.IntSupplier;

/**
 * Thú cưng là cá thể duy nhất. Khi thêm/đọc giỏ, bỏ qua hoàn toàn số lượng được gửi,
 * kể cả thiếu hoặc sai định dạng; luôn dùng 1. Không cộng dồn hoặc sửa số lượng.
 * Dòng đơn mới vẫn phải được kiểm tra nghiêm ngặt, không tự sửa bản chụp đơn cũ.
 */
public final class PetPurchasePolicy extends TypedPurchasePolicy<Pet> {
    public PetPurchasePolicy() { super(Pet.class); }
    @Override public boolean isIndividual() { return true; }
    @Override public int cartQuantity(IntSupplier requestedQuantity) { return 1; }
    @Override public void checkCartAddition(boolean alreadyInCart) {
        if (alreadyInCart) throw new PurchaseException("Thú cưng này đã có trong giỏ hàng");
    }
    @Override public void requireQuantityChange() {
        throw new PurchaseException("Thú cưng chỉ có thể mua 1 cá thể");
    }
    @Override protected void validateQuantity(Pet pet, int quantity) {
        if (quantity != 1) throw new PurchaseException("Thú cưng chỉ có thể mua 1 cá thể");
        if (pet.getStatus() != PetStatus.AVAILABLE) throw new PurchaseException("Thú cưng không còn sẵn sàng để mua.");
    }
    @Override public void consume(Product product, int quantity) {
        validate(product, quantity);
        var pet = entity(product);
        var form = pet.toForm();
        form.setStatus(PetStatus.SOLD);
        pet.update(form);
    }
    @Override public void restore(Product product, int quantity) {
        var pet = entity(product);
        if (quantity != 1 || pet.getStatus() != PetStatus.SOLD)
            throw new PurchaseException("Trạng thái thú cưng không hợp lệ để hoàn kho.");
        var form = pet.toForm();
        form.setStatus(PetStatus.AVAILABLE);
        pet.update(form);
    }
}
