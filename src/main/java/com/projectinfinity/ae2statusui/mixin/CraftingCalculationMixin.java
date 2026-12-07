package com.projectinfinity.ae2statusui.mixin;

import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.stacks.AEKey;
import appeng.crafting.CraftingCalculation;
import com.projectinfinity.ae2statusui.server.CalcLog;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Times how long the server thread spends on each AE2 crafting calculation and names what it was for, for
 * {@link CalcLog}: building it (the constructor snapshots the network's whole inventory, on the caller's thread,
 * normally the server thread; timed from CraftingService.beginCraftingCalculation, see CraftingServiceMixin) plus
 * every tick it waits in simulateFor. logCraftingJob runs on AE2's calculator
 * thread just before the calculation is marked done. Injections are optional (require = 0) and never throw.
 */
@Mixin(value = CraftingCalculation.class, remap = false)
public class CraftingCalculationMixin {
    @Shadow(remap = false)
    @Final
    private AEKey output;
    @Shadow(remap = false)
    @Final
    private long requestedAmount;
    @Shadow(remap = false)
    @Final
    ICraftingSimulationRequester simRequester;

    @Unique
    private String ae2statusui$source;
    @Unique
    private String ae2statusui$key;
    @Unique
    private long ae2statusui$start;
    @Unique
    private long ae2statusui$sliceStart;
    @Unique
    private long ae2statusui$serverNanos;
    @Unique
    private int ae2statusui$ticks;
    @Unique
    private boolean ae2statusui$logged;
    @Unique
    private volatile String ae2statusui$result;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false, require = 0)
    private void ae2statusui$created(CallbackInfo ci) {
        try {
            if (!CalcLog.enabled()) {
                return;
            }
            long now = System.nanoTime();
            ae2statusui$start = CalcLog.buildStart(simRequester, output, requestedAmount, now);
            ae2statusui$source = CalcLog.source(simRequester);
            ae2statusui$key = output.getId() + " by " + ae2statusui$source;
            CalcLog.started(ae2statusui$key, now - ae2statusui$start);
            ae2statusui$serverNanos = now - ae2statusui$start;
        } catch (Throwable t) {
            ae2statusui$key = null;
            CalcLog.failed(t);
        }
    }

    @Inject(method = "simulateFor", at = @At("HEAD"), remap = false, require = 0)
    private void ae2statusui$waitStart(int micros, CallbackInfoReturnable<Boolean> cir) {
        ae2statusui$sliceStart = System.nanoTime();
    }

    @Inject(method = "simulateFor", at = @At("RETURN"), remap = false, require = 0)
    private void ae2statusui$waitEnd(int micros, CallbackInfoReturnable<Boolean> cir) {
        if (ae2statusui$key == null) {
            return;
        }
        try {
            long now = System.nanoTime();
            long spent = now - ae2statusui$sliceStart;
            ae2statusui$serverNanos += spent;
            CalcLog.slice(ae2statusui$key, spent);
            if (cir.getReturnValueZ()) {
                ae2statusui$ticks++;
            } else if (!ae2statusui$logged) {
                // false = already done; AE2 drops the calculation from its tick list after this call.
                ae2statusui$logged = true;
                String result = ae2statusui$result;
                CalcLog.finished(output.getId().toString(), requestedAmount, ae2statusui$source, ae2statusui$key,
                        ae2statusui$serverNanos, now - ae2statusui$start, ae2statusui$ticks,
                        result != null ? result : "failed (exception or cancelled)");
            }
        } catch (Throwable t) {
            ae2statusui$key = null;
            CalcLog.failed(t);
        }
    }

    @Inject(method = "logCraftingJob", at = @At("HEAD"), remap = false, require = 0)
    private void ae2statusui$planned(ICraftingPlan plan, CallbackInfo ci) {
        if (ae2statusui$key == null) {
            return;
        }
        try {
            ae2statusui$result = plan.simulation()
                    ? "missing items (" + plan.missingItems().size() + " kinds)"
                    : "plan for " + plan.finalOutput().amount() + ", " + plan.bytes() + " bytes";
        } catch (Throwable t) {
            ae2statusui$result = "plan (unreadable)";
        }
    }
}
