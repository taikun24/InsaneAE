package jp.main.taikun.insaneae.provider;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/** The provider-owned Contract 3 handoff, independent of the optional ACO API classes. */
public final class AcoProcessingBatch {
    private AcoProcessingBatch() {
    }

    public static boolean owns(Object provider) {
        // Subclasses such as the Quantum CPU can implement a different bulk crafting contract.
        return provider != null && provider.getClass() == InsanePatternProviderLogic.class;
    }

    public static boolean supports(Object provider, Object pattern) {
        return owns(provider) && pattern instanceof IPatternDetails details
                && ProcessingBulkPush.contractSupports((InsanePatternProviderLogic) provider, details);
    }

    public static long capacity(Object provider, Object pattern, long offered) {
        if (!owns(provider) || !(pattern instanceof IPatternDetails details) || offered <= 0) {
            return 0;
        }
        var perCraft = ProcessingBulkPush.contractInputs(details);
        return perCraft == null ? 0 : ProcessingBulkPush.contractCapacity(
                (InsanePatternProviderLogic) provider, details, perCraft, offered);
    }

    @Nullable
    public static Payload prepare(Object provider, Object pattern, long offered) {
        if (!owns(provider) || !(pattern instanceof IPatternDetails details) || offered <= 0) {
            return null;
        }
        var perCraft = ProcessingBulkPush.contractInputs(details);
        if (perCraft == null || ProcessingBulkPush.contractCapacity(
                (InsanePatternProviderLogic) provider, details, perCraft, offered) != offered) {
            return null;
        }
        var count = BigInteger.valueOf(offered);
        Map<Object, BigInteger> inputs = new LinkedHashMap<>();
        perCraft.forEach((key, amount) -> inputs.put(key, BigInteger.valueOf(amount).multiply(count)));
        Map<Object, BigInteger> outputs = new LinkedHashMap<>();
        for (var output : details.getOutputs()) {
            if (output.amount() <= 0) {
                return null;
            }
            outputs.merge(output.what(), BigInteger.valueOf(output.amount()).multiply(count), BigInteger::add);
        }
        return new Payload(inputs, outputs, perCraft);
    }

    public static boolean commit(Object provider, Object pattern, long offered, Payload payload) {
        if (!owns(provider) || !(pattern instanceof IPatternDetails details) || offered <= 0
                || !payload.perCraft().equals(ProcessingBulkPush.contractInputs(details))) {
            return false;
        }
        return ProcessingBulkPush.commitContractBatch(
                (InsanePatternProviderLogic) provider, details, payload.perCraft(), offered);
    }

    public record Payload(Map<Object, BigInteger> inputs, Map<Object, BigInteger> outputs,
                          Map<AEKey, Long> perCraft) {
    }
}
