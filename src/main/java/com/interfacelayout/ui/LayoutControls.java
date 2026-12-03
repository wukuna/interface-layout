package com.interfacelayout.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import net.runelite.client.ui.ColorScheme;

final class LayoutControls
{
	private final List<Runnable> updates = new ArrayList<>();
	private final Map<String, JComponent[]> helpTargets = new HashMap<>();
	private final LayoutSettings settings;
	private boolean refreshing;

	LayoutControls(LayoutSettings settings)
	{
		this.settings = settings;
	}

	static JPanel column()
	{
		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setBackground(SidebarStyle.BACKGROUND);
		panel.setAlignmentX(0);
		return panel;
	}

	void refresh()
	{
		refreshing = true;
		try
		{
			for (Runnable update : updates)
				update.run();
		}
		finally
		{
			refreshing = false;
		}
	}

	void heading(JPanel parent, String text)
	{
		JLabel label = new JLabel(text);
		label.setForeground(SidebarStyle.ACCENT);
		label.setBorder(BorderFactory.createEmptyBorder(12, 0, 5, 0));
		label.setAlignmentX(0);
		parent.add(label);
	}

	JPanel section(JPanel parent, String title, boolean expanded)
	{
		return SidebarStyle.section(parent, title, expanded);
	}

	void tooltip(String key, String text)
	{
		String html = "<html><body style='width:230px'>"
				+ text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + "</body></html>";
		for (JComponent target : helpTargets.get(key))
		{
			target.setToolTipText(html);
			target.getAccessibleContext().setAccessibleDescription(text);
		}
	}

	JPanel when(JPanel parent, BooleanSupplier visible)
	{
		JPanel panel = column();
		panel.setBorder(
				BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 2, 0, 0, SidebarStyle.BORDER),
						BorderFactory.createEmptyBorder(2, 7, 4, 0)));
		parent.add(panel);
		updates.add(() -> panel.setVisible(visible.getAsBoolean()));
		return panel;
	}

	void toggle(JPanel parent, String key, String label, BooleanSupplier current, boolean inverted)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		row.setAlignmentX(0);
		JLabel text = new JLabel("<html><body style='width:120px'>" + label + "</body></html>");
		text.setForeground(SidebarStyle.TEXT);
		text.setFont(SidebarStyle.FONT);
		JCheckBox box = new JCheckBox();
		SidebarStyle.control(box);
		box.setName(key);
		box.getAccessibleContext().setAccessibleName(label);
		text.setLabelFor(box);
		helpTargets.put(key, new JComponent[] { text, box, row });
		row.add(text, BorderLayout.CENTER);
		row.add(box, BorderLayout.EAST);
		row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
		parent.add(row);
		updates.add(() -> box.setSelected(current.getAsBoolean() != inverted));
		box.addActionListener(e ->
		{
			if (!refreshing)
				settings.set(key, box.isSelected() != inverted);
		});
	}

	<T> void choice(JPanel parent, String name, String label, T[] values, Supplier<T> current, Consumer<T> change)
	{
		JComboBox<T> combo = new JComboBox<>(values);
		combo.setName(name);
		SidebarStyle.control(combo);
		combo.getAccessibleContext().setAccessibleName(label);
		combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
		combo.setAlignmentX(0);
		combo.setPreferredSize(new Dimension(195, 25));
		helpTargets.put(name, new JComponent[] { label(parent, label, combo), combo });
		updates.add(() -> combo.setSelectedItem(current.get()));
		combo.addActionListener(e ->
		{
			if (!refreshing && combo.getSelectedIndex() >= 0)
				change.accept(values[combo.getSelectedIndex()]);
		});
	}

	<T> void choice(JPanel parent, String key, String label, T[] values, Supplier<T> current)
	{
		choice(parent, key, label, values, current, value -> settings.set(key, value));
	}

	void number(JPanel parent, String key, String label, IntSupplier current, int min, int max)
	{
		JSpinner spinner = new JSpinner(new SpinnerNumberModel(min, min, max, 1));
		spinner.setName(key);
		SidebarStyle.control(spinner);
		spinner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
		spinner.setAlignmentX(0);
		helpTargets.put(key, new JComponent[] { label(parent, label, spinner), spinner });
		updates.add(() -> spinner.setValue(Math.max(min, Math.min(max, current.getAsInt()))));
		spinner.addChangeListener(e ->
		{
			if (!refreshing)
				settings.set(key, spinner.getValue());
		});
	}

	void button(JPanel parent, String text, Runnable action)
	{
		JButton button = new JButton(text);
		SidebarStyle.control(button);
		button.setAlignmentX(0);
		button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		button.addActionListener(e -> action.run());
		parent.add(button);
	}

	void color(JPanel parent, String key, String title, Supplier<Color> current)
	{
		var button = new net.runelite.client.ui.components.ColorJButton("", current.get());
		button.setName(key);
		button.getAccessibleContext().setAccessibleName(title);
		button.setAlignmentX(0);
		button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
		helpTargets.put(key, new JComponent[] { label(parent, title, button), button });
		updates.add(() -> button.setColor(current.get()));
		button.addActionListener(event -> settings.pickColor(parent, key, title, current.get()));
	}

	void orbOrder(JPanel parent, Supplier<String> current)
	{
		javax.swing.DefaultListModel<com.interfacelayout.layout.orbs.OrbOrder> model = new javax.swing.DefaultListModel<>();
		javax.swing.JList<com.interfacelayout.layout.orbs.OrbOrder> list = new javax.swing.JList<>(model);
		list.setName("orbStackOrder");
		list.setVisibleRowCount(4);
		list.setAlignmentX(0);
		helpTargets.put("orbStackOrder", new JComponent[] { list });
		list.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
		list.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));
		parent.add(list);
		updates.add(() ->
		{
			com.interfacelayout.layout.orbs.OrbOrder selected = list.getSelectedValue();
			List<com.interfacelayout.layout.orbs.OrbOrder> order = com.interfacelayout.layout.orbs.OrbOrder
					.backToFront(current.get());
			java.util.Collections.reverse(order);
			if (java.util.Collections.list(model.elements()).equals(order))
				return;
			model.clear();
			order.forEach(model::addElement);
			if (selected != null)
				list.setSelectedValue(selected, false);
			else
				list.setSelectedIndex(0);
		});
		button(parent, "Bring forward", () ->
		{
			if (list.getSelectedValue() != null)
				settings.moveOrb(list.getSelectedValue(), 1);
		});
		button(parent, "Send backward", () ->
		{
			if (list.getSelectedValue() != null)
				settings.moveOrb(list.getSelectedValue(), -1);
		});
	}

	private JLabel label(JPanel parent, String text, JComponent control)
	{
		JLabel label = new JLabel(text);
		label.setForeground(SidebarStyle.TEXT);
		label.setFont(SidebarStyle.FONT);
		label.setAlignmentX(0);
		label.setLabelFor(control);
		label.setBorder(BorderFactory.createEmptyBorder(5, 0, 3, 0));
		parent.add(label);
		parent.add(control);
		return label;
	}
}
