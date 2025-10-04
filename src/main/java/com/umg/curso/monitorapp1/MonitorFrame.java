/*
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 400, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 300, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * @param args the command 
    // Variables declaration - do not modify//GEN-BEGIN:variables
    // End of variables declaration//GEN-END:variables
*/
package com.umg.curso.monitorapp1;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.Timer;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.chart.plot.PlotOrientation;

import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;
import oshi.hardware.HardwareAbstractionLayer;
import java.util.Comparator;

public class MonitorFrame extends JFrame {
    private JPanel panelGrafico;
    private JTable tablaProcesos;
    private JTextArea barraEstado;
    private Timer timer;
    private DefaultTableModel modeloTabla;
    private DefaultCategoryDataset datasetCpu;
    private DefaultCategoryDataset datasetMemoria;

    private long[] prevTicks;

    public MonitorFrame() {
        setTitle("Monitor de Sistema");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Panel de gráficos
        panelGrafico = new JPanel(new GridLayout(1, 2));
        add(panelGrafico, BorderLayout.CENTER);

        // Barra de estado
        barraEstado = new JTextArea(3, 0);
        barraEstado.setEditable(false);
        add(new JScrollPane(barraEstado), BorderLayout.SOUTH);

        // Tabla de procesos
        modeloTabla = new DefaultTableModel(new Object[]{
                "PID", "Nombre", "CPU (%)", "Memoria (MB)", "Hilos", "Estado"
        }, 0);
        tablaProcesos = new JTable(modeloTabla);
        add(new JScrollPane(tablaProcesos), BorderLayout.EAST);

        // Colorear filas según uso de CPU
        tablaProcesos.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                try {
                    double cpu = Double.parseDouble(table.getValueAt(row, 2).toString());
                    c.setBackground(cpu > 50 ? Color.RED : Color.WHITE);
                } catch (Exception e) {
                    c.setBackground(Color.WHITE);
                }
                return c;
            }
        });

        // Configuración de gráficos
        datasetCpu = new DefaultCategoryDataset();
        datasetMemoria = new DefaultCategoryDataset();
        panelGrafico.add(createChartPanel("Uso de CPU", datasetCpu));
        panelGrafico.add(createChartPanel("Uso de Memoria", datasetMemoria));

        // Inicializar ticks del procesador
        prevTicks = new long[CentralProcessor.TickType.values().length];

        // Timer para actualización periódica
        timer = new Timer(2000, e -> actualizarDatos());
        timer.start();
    }

    private JPanel createChartPanel(String title, DefaultCategoryDataset dataset) {
        JFreeChart chart = ChartFactory.createLineChart(
                title, "Tiempo", "Porcentaje", dataset,
                PlotOrientation.VERTICAL, true, true, false
        );
        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(400, 300));
        return chartPanel;
    }

    private void actualizarDatos() {
        // Limpiar tabla y datasets
        modeloTabla.setRowCount(0);
        long timestamp = System.currentTimeMillis();

        SystemInfo si = new SystemInfo();
        HardwareAbstractionLayer hal = si.getHardware();
        OperatingSystem os = si.getOperatingSystem();

        CentralProcessor cpu = hal.getProcessor();
        GlobalMemory memoria = hal.getMemory();

        // Calcular uso de CPU
        long[] ticks = cpu.getSystemCpuLoadTicks();
        double cpuLoad = cpu.getSystemCpuLoadBetweenTicks(prevTicks) * 100;
        prevTicks = ticks;

        // Calcular uso de memoria
        long usedMem = memoria.getTotal() - memoria.getAvailable();
        double memLoadPercent = usedMem * 100.0 / memoria.getTotal();

        // Actualizar gráficos
        datasetCpu.addValue(cpuLoad, "CPU", String.valueOf(timestamp));
        datasetMemoria.addValue(memLoadPercent, "Memoria", String.valueOf(timestamp));

        // Actualizar barra de estado
        barraEstado.setText(String.format("CPU total: %.2f%%  |  Memoria usada: %d MB",
                cpuLoad, usedMem / (1024 * 1024)));

        // Obtener procesos (sin comparador, solo top 20 por uso de memoria)
        List<OSProcess> procesos = os.getProcesses(
    p -> true, // Predicate que acepta todos los procesos
    Comparator.comparingLong(OSProcess::getResidentSetSize).reversed(), // Ordenar por memoria descendente
    20 // Limitar a los 20 primeros
);
        procesos = procesos.stream().limit(20).collect(Collectors.toList());

        for (OSProcess proceso : procesos) {
            modeloTabla.addRow(new Object[]{
                    proceso.getProcessID(),
                    proceso.getName(),
                    String.format("%.2f", proceso.getProcessCpuLoadCumulative() * 100),
                    proceso.getResidentSetSize() / (1024 * 1024),
                    proceso.getThreadCount(),
                    proceso.getState()
            });
        }
    }
}





