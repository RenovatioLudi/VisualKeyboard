package gtnhqol.visualkeyboard.mixin;

import gtnhqol.visualkeyboard.Search;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Predicate;

/** Gives plain search text GTNH's matching in place of Searchables', with the category headings GTNH keeps. */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsScreen", remap = false)
public abstract class ControllingSearchMixin {

    @Redirect(method = "filterKeys(Ljava/lang/String;)V", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/blamejared/searchables/api/SearchableType;filterEntries(Ljava/util/List;Ljava/lang/String;"
                    + "Ljava/util/function/Predicate;)Ljava/util/List;"))
    private List<?> visualkeyboard$search(@Coerce Object searchable, List<?> entries, String query,
            Predicate<Object> shown) {
        return Search.filter(this, searchable, entries, query, shown);
    }

    @Inject(method = "filterKeys(Ljava/lang/String;)V", at = @At("RETURN"), remap = false)
    private void visualkeyboard$headings(String query, CallbackInfo ci) {
        Search.addHeadings(this, query);
    }
}
