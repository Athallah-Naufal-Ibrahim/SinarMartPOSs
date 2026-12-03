
package sinarmartpos;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            new FormBarang().setVisible(true);
        });

    }
}
