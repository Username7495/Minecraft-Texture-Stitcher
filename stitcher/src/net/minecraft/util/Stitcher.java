package net.minecraft.util;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.minecraft.util.gui.StitcherGui;

public class Stitcher implements Loggable {
	public final Map positions = new HashMap();
	public int max;
	public BufferedImage tmpimage;
	public BufferedImage glueimage;
	public int ImgRows;
	public ArrayList<BufferedImage> imagelist1 = new ArrayList();
	public int TxtNumRows = 16;
	public Graphics gr;
	public HashMap<BufferedImage, HashMap<Integer, String>> imagesremoved = new HashMap();

	public void addPosition(int position, String name) {
		this.positions.put(position, name);
	}

	public void loadPositions(InputStream stream, Loggable log) throws IOException {
		BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
		List arr = new ArrayList();

		String line;
		for (int linenum = 0; (line = reader.readLine()) != null; linenum++) {
			try {
				String[] t = line.split("-", 2);
				String[] coords = t[0].trim().split(",");
				int x = Integer.parseInt(coords[0].trim());
				int y = Integer.parseInt(coords[1].trim());
				this.addPosition(x + y * 16, t[1].trim());
				arr.add(x + y * 16);
			} catch (Throwable var11) {
				log.log("Couldn't read line " + linenum + ": " + var11.getMessage());
			}
		}

		this.max = 0;
		Object[] iarr = arr.toArray();

		for (int i = 1; i < iarr.length; i++) {
			if ((Integer)iarr[i] > this.max) {
				this.max = (Integer)iarr[i];
			}
		}

		reader.close();
	}

	public void stitch(OutputStream stream, String string2, String string, ZipFile input) throws IOException {
		this.imagelist1.clear();
		this.loadPositions(Stitcher.class.getResourceAsStream("/" + string + ".txt"), this);
		int num = 0;
		int num2 = this.max;

		for (int i = num; i <= num2; i++) {
			String posStr = (String)this.positions.get(i);
			this.log("Stitching assets/minecraft/textures/" + string2 + " '" + posStr + "' ...");
			ZipEntry entry = input.getEntry("assets/minecraft/textures/" + string2 + "/" + posStr + ".png");
			if (entry == null) {
				this.tmpimage = ImageIO.read(Stitcher.class.getResourceAsStream("/null.png"));
				this.imagelist1.add(this.tmpimage);
			} else if (posStr == null) {
				this.tmpimage = ImageIO.read(Stitcher.class.getResourceAsStream("/null.png"));
				this.imagelist1.add(this.tmpimage);
			} else {
				BufferedImage name = ImageIO.read(input.getInputStream(entry));
				this.imagelist1.add(name);
			}
		}

		this.tmpimage = (BufferedImage)this.imagelist1.get(0);
		this.ImgRows = this.TxtNumRows;
		if (this.ImgRows == 0) {
			this.ImgRows = this.imagelist1.size();
		}

		double num3;
		if (this.imagelist1.size() > this.ImgRows) {
			num3 = this.RoundUP((double)this.imagelist1.size() / (double)this.ImgRows);
		} else {
			num3 = 1.0;
			this.ImgRows = this.imagelist1.size();
		}

		this.tmpimage = (BufferedImage)this.imagelist1.get(0);
		this.glueimage = new BufferedImage(this.tmpimage.getWidth() * this.ImgRows, this.tmpimage.getHeight() * (int)Math.ceil(num3), 6);
		this.gr = this.glueimage.getGraphics();
		int num4 = 0;
		int num5 = 0;
		int num6 = (int)Math.ceil(num3 - 1.0);

		for (int j = num5; j <= num6; j++) {
			int num7 = 0;
			int num8 = this.ImgRows - 1;

			for (int k = num7; k <= num8; k++) {
				if (num4 < this.imagelist1.size()) {
					this.tmpimage = (BufferedImage)this.imagelist1.get(0);
					BufferedImage bimg = (BufferedImage)this.imagelist1.get(num4);
					if (bimg.getWidth() <= this.tmpimage.getWidth() && bimg.getHeight() <= this.tmpimage.getHeight()) {
						this.gr.drawImage(bimg, k * this.tmpimage.getWidth(), j * this.tmpimage.getHeight(), this.tmpimage.getWidth(), this.tmpimage.getHeight(), null);
						num4++;
					} else {
						HashMap<Integer, String> arse = new HashMap();
						arse.put(num4, string2);
						this.imagesremoved.put(bimg, arse);
						this.tmpimage = ImageIO.read(Stitcher.class.getResourceAsStream("/anim.png"));
						this.gr.drawImage(this.tmpimage, k * this.tmpimage.getWidth(), j * this.tmpimage.getHeight(), this.tmpimage.getWidth(), this.tmpimage.getHeight(), null);
						num4++;
					}
				} else {
					this.tmpimage = ImageIO.read(Stitcher.class.getResourceAsStream("/null.png"));
					this.gr.drawImage(this.tmpimage, k * this.tmpimage.getWidth(), j * this.tmpimage.getHeight(), this.tmpimage.getWidth(), this.tmpimage.getHeight(), null);
				}
			}
		}

		ImageIO.write(this.glueimage, "png", stream);
	}

	public double RoundUP(double DoubleToRoundUP) {
		int num = (int)Math.ceil(DoubleToRoundUP);
		double num2 = (double)num - DoubleToRoundUP;
		return num2 == 0.0 ? DoubleToRoundUP : new BigDecimal(DoubleToRoundUP).setScale(1, RoundingMode.DOWN).doubleValue();
	}

	@Override
	public void log(String var1) {
		StitcherGui.log.append(var1 + "\n");
		StitcherGui.log.setCaretPosition(StitcherGui.log.getDocument().getLength());
	}
}
