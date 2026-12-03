package com.interfacelayout.ui;

import java.awt.Dimension;
import java.awt.Point;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.*;

public class OrbOrderRefreshTest
{
	@Test
	public void refreshingAnUnrelatedSettingDoesNotScrollToTheOrbOrderList() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			LayoutControls controls = new LayoutControls(new LayoutSettings());
			JPanel page = LayoutControls.column();
			JPanel spacer = new JPanel();
			spacer.setPreferredSize(new Dimension(200, 1200));
			page.add(spacer);
			controls.orbOrder(page, () -> "");
			JList<?> list = (JList<?>) page.getComponent(1);
			JScrollPane scroll = new JScrollPane(page);
			scroll.setSize(225, 300);
			page.setSize(210, 1450);
			page.doLayout();
			scroll.doLayout();
			controls.refresh();
			list.setSelectedIndex(2);
			scroll.getViewport().setViewPosition(new Point(0, 120));
			for (int i = 0; i < 10; i++)
				controls.refresh();
			assertEquals(120, scroll.getViewport().getViewPosition().y);
			assertEquals(2, list.getSelectedIndex());
		});
	}
}
