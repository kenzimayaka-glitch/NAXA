package cm.naxa.mynaxa;

import org.junit.Test;

public class ReadContractTest {
    @Test public void rejectsUnknownDataAndProjectsTrustedStates() {
        ContractCheck.main(new String[0]);
    }
}
