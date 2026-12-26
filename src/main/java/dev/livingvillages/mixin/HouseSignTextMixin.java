package dev.livingvillages.mixin;

import dev.livingvillages.client.house.HouseSignLanguage;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Просит клиент заново подготовить строки таблички дома после смены языка.
@Mixin(SignText.class)
abstract class HouseSignTextMixin {
    @Shadow private FormattedCharSequence[] renderMessages;
    @Unique private int livingvillages$languageRevision = -1;

    @Inject(method = "getRenderMessages", at = @At("HEAD"))
    private void updateHouseText(boolean filtered, Function<Component, FormattedCharSequence> prepare,
            CallbackInfoReturnable<FormattedCharSequence[]> callback) {
        int current = HouseSignLanguage.revision();
        if (livingvillages$languageRevision == current) return;
        livingvillages$languageRevision = current;
        if (HouseSignLanguage.houseText((SignText)(Object)this)) renderMessages = null;
    }
}
