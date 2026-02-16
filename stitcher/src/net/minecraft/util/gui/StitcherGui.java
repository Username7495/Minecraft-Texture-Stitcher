package net.minecraft.util.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map.Entry;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.minecraft.util.Loggable;
import net.minecraft.util.Stitcher;

public class StitcherGui extends JPanel implements Loggable {
	public static final JTextArea log = new JTextArea();
	private final JScrollPane scroll = new JScrollPane(log, 22, 31);
	private static final byte[] BUFFER = new byte[10485760];

	public StitcherGui() {
		this.setPreferredSize(new Dimension(670, 480));
		this.setLayout(new BorderLayout());
		log.setEditable(false);
		log.setWrapStyleWord(true);
		log.setLineWrap(true);
		this.add(this.scroll);
	}

	public void load() {
		JFileChooser chooser = new JFileChooser();
		File minecraftDir = this.getMinecraftDirectory();
		this.log("Initialized. Please select a texturepack (zip only)/jar file for conversion. The output will be saved to the same directory in a separate zip/jar.");
		chooser.setFileFilter(new FileNameExtensionFilter("Jar files", new String[]{"jar"}));
		chooser.setFileFilter(new FileNameExtensionFilter("Zip texture packs", new String[]{"zip"}));
		if (minecraftDir != null && minecraftDir.exists()) {
			File input = new File(minecraftDir, "texturepacks");
			if (input.isDirectory()) {
				chooser.setCurrentDirectory(input);
			}
		}

		if (chooser.showDialog(this, "Convert Texturepack/jar file") == 0 && chooser.getSelectedFile().isFile()) {
			File input = chooser.getSelectedFile();
			File output = new File(input.getParentFile(), "converted-" + input.getName());
			this.log("Selected texturepack/jar file '" + input.getAbsolutePath() + "'");
			this.log("Output will be saved to '" + output.getAbsolutePath() + "'");

			try {
				this.stitch(input, output);
				this.log("All done!");
				this.log("Your assets/minecraft/textures/item/*.png and assets/minecraft/textures/block/*.png have been stitched.");
				this.log("The stitched images are named terrain.png and gui/items.png.");
				this.log("Animations or textures that are larger than expected can be found in anim/item/*.png and anim/block/*.png respectively.");
			} catch (Throwable var6) {
				this.log("Error unstitching file!");
				this.log(this.getExceptionMessage(var6));
				this.log("Stopping...");
			}
		} else {
			System.exit(0);
		}
	}

	public String getExceptionMessage(Throwable exception) {
		StringWriter writer = null;
		PrintWriter printWriter = null;
		String result = exception.toString();

		try {
			writer = new StringWriter();
			printWriter = new PrintWriter(writer);
			exception.printStackTrace(printWriter);
			result = writer.toString();
		} finally {
			try {
				if (writer != null) {
					writer.close();
				}

				if (printWriter != null) {
					printWriter.close();
				}
			} catch (IOException var10) {
			}
		}

		return result;
	}

	public void stitch(File inputFile, File outputFile) throws IOException {
		ZipFile input = new ZipFile(inputFile);
		ZipOutputStream result = new ZipOutputStream(new FileOutputStream(outputFile));
		Enumeration entries = input.entries();
		boolean FilenameListBlocks = false;
		boolean FilenameListItems = false;
		this.log("Creating a copy of the texturepack/jar file...");
		Stitcher unstitcher = new Stitcher();

		while (entries.hasMoreElements()) {
			ZipEntry entry = (ZipEntry)entries.nextElement();
			if (entry.getName().contains("assets/minecraft/textures/block") && !entry.getName().contains("assets/minecraft/textures/item")) {
				if (!entry.isDirectory() && entry.getName().endsWith(".png")) {
					FilenameListBlocks = true;
				}
			} else if (entry.getName().contains("assets/minecraft/textures/block") || !entry.getName().contains("assets/minecraft/textures/item")) {
				this.log("Copying " + entry.getName());
				result.putNextEntry(new ZipEntry(entry.getName()));
				copy(input.getInputStream(entry), result);
				result.closeEntry();
			} else if (!entry.isDirectory() && entry.getName().endsWith(".png")) {
				FilenameListItems = true;
			}
		}

		if (FilenameListBlocks) {
			this.log("Stitching terrain.png...");
			result.putNextEntry(new ZipEntry("terrain.png"));
			unstitcher.stitch(result, "block", "blocks", input);
			result.closeEntry();
		}

		if (FilenameListItems) {
			this.log("Stitching items.png...");
			result.putNextEntry(new ZipEntry("gui/items.png"));
			unstitcher.stitch(result, "item", "items", input);
			result.closeEntry();
		}

		if (unstitcher.imagesremoved != null) {
			this.log("Saving animations...");

			for (Entry map$Entry5 : unstitcher.imagesremoved.entrySet()) {
				BufferedImage bimg = (BufferedImage)map$Entry5.getKey();
				HashMap<Integer, String> hmis = (HashMap<Integer, String>)map$Entry5.getValue();

				for (Entry map$Entry1 : hmis.entrySet()) {
					int integer = (Integer)map$Entry1.getKey();
					String str = (String)map$Entry1.getValue();
					String str2;
					if (str == "block") {
						str2 = "terrain";
					} else if (str == "item") {
						str2 = "items";
					} else {
						str2 = str;
					}

					result.putNextEntry(new ZipEntry("anim/" + str + "/" + str2 + "_" + integer + ".png"));
					ImageIO.write(bimg, "png", result);
				}
			}

			result.closeEntry();
		}

		input.close();
		result.close();
	}

	private File getMinecraftDirectory() {
		String home = System.getProperty("user.home", ".");
		File dir;
		switch (StitcherGui.OSHelper.OS[getPlatform().ordinal()]) {
			case 1:
			case 2:
				dir = new File(home, ".minecraft/");
				break;
			case 3:
				String applicationData = System.getenv("APPDATA");
				if (applicationData != null) {
					dir = new File(applicationData, ".minecraft/");
				} else {
					dir = new File(home, ".minecraft/");
				}
				break;
			case 4:
				dir = new File(home, "Library/Application Support/minecraft");
				break;
			default:
				dir = new File(home, "minecraft/");
		}

		return dir;
	}

	public static StitcherGui.OS getPlatform() {
		String osName = System.getProperty("os.name").toLowerCase();
		return osName.contains("win")
			? StitcherGui.OS.WINDOWS
			: (
				osName.contains("mac")
					? StitcherGui.OS.MACOS
					: (
						osName.contains("solaris")
							? StitcherGui.OS.SOLARIS
							: (
								osName.contains("sunos")
									? StitcherGui.OS.SOLARIS
									: (osName.contains("linux") ? StitcherGui.OS.LINUX : (osName.contains("unix") ? StitcherGui.OS.LINUX : StitcherGui.OS.UNKNOWN))
							)
					)
			);
	}

	@Override
	public void log(String text) {
		log.append(text + "\n");
		log.setCaretPosition(log.getDocument().getLength());
	}

	public static void main(String[] args) {
		StitcherGui gui = new StitcherGui();

		try {
			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
		} catch (Throwable var3) {
		}

		JFrame frame = new JFrame("Minecraft Texture Stitcher");
		frame.add(gui);
		frame.pack();
		frame.setLocationRelativeTo(null);
		frame.setVisible(true);
		frame.addWindowListener(new WindowAdapter() {
			public void windowClosing(WindowEvent we) {
				System.exit(0);
			}
		});
		gui.load();
	}

	public static void copy(InputStream input, OutputStream output) throws IOException {
		int bytesRead;
		while ((bytesRead = input.read(BUFFER)) != -1) {
			output.write(BUFFER, 0, bytesRead);
		}
	}

	public static enum OS {
		LINUX("LINUX", 0),
		SOLARIS("SOLARIS", 1),
		WINDOWS("WINDOWS", 2),
		MACOS("MACOS", 3),
		UNKNOWN("UNKNOWN", 4);

		private static final StitcherGui.OS[] VALUES = new StitcherGui.OS[]{LINUX, SOLARIS, WINDOWS, MACOS, UNKNOWN};

		private OS(String var1, int var2) {
		}
	}

	static class OSHelper {
		static final int[] OS = new int[StitcherGui.OS.values().length];

		static {
			try {
				OS[StitcherGui.OS.LINUX.ordinal()] = 1;
			} catch (NoSuchFieldError var4) {
			}

			try {
				OS[StitcherGui.OS.SOLARIS.ordinal()] = 2;
			} catch (NoSuchFieldError var3) {
			}

			try {
				OS[StitcherGui.OS.WINDOWS.ordinal()] = 3;
			} catch (NoSuchFieldError var2) {
			}

			try {
				OS[StitcherGui.OS.MACOS.ordinal()] = 4;
			} catch (NoSuchFieldError var1) {
			}
		}
	}
}
