
import java.util.ArrayList;
import java.util.List;



public class PhilosopherIdRegistry {
    private List<Integer> usedIdList = new ArrayList();

    // The list containing the previously freed id
    private List<Integer> freedIdList = new ArrayList();

    // The list containing the next possible id value to attribute
    private List<Integer> nextIdList = new ArrayList();
}
