package com.github._7000toni.auto.chart;
import java.io.File;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;

import com.github._7000toni.auto.Main;
import com.github._7000toni.auto.canvasnode.CanvasNode;
import com.github._7000toni.auto.canvasnode.ICanvasNode;
import com.github._7000toni.auto.canvasnode.NodeIsland;
import com.github._7000toni.auto.canvasnode.NodeManager;
import com.github._7000toni.auto.canvasnode.button.CanvasButton;
import com.github._7000toni.auto.canvasnode.scrollbar.IScrollBarOwner;
import com.github._7000toni.auto.chart.drawing.Line;
import com.github._7000toni.auto.dataset.Dataset;
import com.github._7000toni.auto.dataset.Dataset.Candlestick;
import com.github._7000toni.auto.dataset.Dataset.DataPair;
import com.github._7000toni.auto.dataset.timeframe.Timeframe;
import com.github._7000toni.auto.marketreplay.MarketReplay;
import com.github._7000toni.auto.marketreplay.MarketReplayNode;
import com.github._7000toni.auto.marketreplay.trade.PendingTrade;
import com.github._7000toni.auto.marketreplay.trade.PendingTradePair;
import com.github._7000toni.auto.marketreplay.trade.Trade;
import com.github._7000toni.auto.marketreplay.trade.history.ITradeHistory;
import com.github._7000toni.auto.marketreplay.trade.history.LoadingHistory;
import com.github._7000toni.auto.marketreplay.trade.history.TradeHistoryComparator;
import com.github._7000toni.auto.marketreplay.trade.history.TradeHistoryPlotter;
import com.github._7000toni.auto.miscellaneous.Round;
import com.github._7000toni.auto.settings.ColourSettings;
import com.github._7000toni.auto.settings.ColourSettings.ColourIndex;
import com.github._7000toni.auto.settings.MiscellaneousSettings;
import com.github._7000toni.auto.tree.TNode;
import com.github._7000toni.auto.tree.Tree;

import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class ChartNode extends CanvasNode implements IScrollBarOwner {
	public final static double CNDL_MOVE_COEF = 0.001;
	public final static int CNDL_INDX_MOVE_COEF = 2;
	
	public final static double TICK_MOVE_COEF = 0.001;
	public final static int TICK_INDX_MOVE_COEF = 3;	
	
	public final static double LINE_PRESS_MARGIN = 5;
	
	public final static double CHT_MARGIN = 5;
	public final static double INFO_MARGIN = 5;
	public final static double CHT_DATA_MARGIN_COEF = 0.45;		
	public final static double END_MARGIN_COEF = 1/1.5;
	
	public final static double CNDL_WDTH_COEF = 0.005;
	public final static double CNDL_SPAC_COEF = 0.4;
	
	private Chart c;
	private Dataset data;
	private CrossHair crossHair;
	private Timeframe tf = null;
	private char lineChartDataPoint = 'c';
	private boolean tfChanged = false;
	private NodeManager nodeMan;
	private TNode<ICanvasNode> nodeManNode;	
	
	private BooleanProperty focusedChart = new SimpleBooleanProperty(false);
	private double range;	
	private double lowest;
	private double highest;
	private int numDataPoints = 1495;//299	
	private int startIndex;
	private int endIndex;
	private double tickSizeOnChart;
	private double conversionVar;
	private double dataMarginTickSize;
	private double xDiff;
	private double fontSize;
	private double chtDataMargin;
	private double chartInitPos;
	private boolean endMargin = false;
	private boolean replayMode = false;
	private boolean keepStartIndex = false;
	private MarketReplay mr;
	private MarketReplayNode mrn;
	private BooleanProperty drawMRN = new SimpleBooleanProperty(false);	
	private double dragDiffAccum = 0;		
	private boolean mrnDragged = false;
	
	private int lineHighlighted = -1;
	private boolean lineDragging = false;
	private boolean measuring = false;
	private boolean measuringRisk = false;
	private double measuredRisk = 0;
	private double startX = 0;
	private double startY = 0;
	private double endX = 0;
	private double endY = 0;
	
	private BooleanProperty drawCandlesticks = new SimpleBooleanProperty(false);
	private double candlestickWidth;
	private double candlestickSpacing;
	private int numCandlesticks;
	
	private ChartButtonVanGoghs cbvg;

	private CanvasButton chartShortcut;
	private DateMargin dateMargin;
	private BooleanProperty drawChartShortcut = new SimpleBooleanProperty(true);
	private TNode<ICanvasNode> ctsNode;	
	private TNode<ICanvasNode> chartNode;	
	private ChartMarketReplayButtons cmrb;
	private BooleanProperty skipDraw = new SimpleBooleanProperty(false);
	private Dataset.Candlestick lastCandlestick;
	private Dataset.Candlestick lastReplayCandlestick;
	private static BooleanProperty drawCrosshair = new SimpleBooleanProperty(true);
	private NodeIsland tfi;
	private BooleanProperty drawTFI = new SimpleBooleanProperty(false);	
	
	private boolean printSpeed = false;
	private double t = 0;
	private int c2 = 0;
	
	private TradeHistoryPlotter thp;
	private ArrayList<ITradeHistory> hst;
	private BooleanProperty plotHst = new SimpleBooleanProperty(false);
	private LoadingHistory lhst;
	
	public ChartNode(double width, double height, Stage stage, Dataset data, Chart c, Tree<ICanvasNode> sceneGraph) throws Exception {
		constructorStuff(width, height, stage, data, c, sceneGraph);
	}
	
	private void constructorStuff(double widthParam, double heightParam, Stage stage, Dataset data, Chart c, Tree<ICanvasNode> sceneGraph) throws Exception {		
		this.width.set(widthParam);
		this.height.set(heightParam);
		this.data = data;
		this.tf = data.getTimeframe(Dataset.BASE_TF_NAME);
		this.c = c;
		gc = c.graphicsContext();		
		fontSize = gc.getFont().getSize();
		cbvg = new ChartButtonVanGoghs(this);	
		chartShortcut = new CanvasButton(gc, 10, 10, CHT_MARGIN + width.get() - 15, CHT_MARGIN + 5, null);
		chartShortcut.setOnMouseMoved(e -> {
			setFocusedChart(false);
		});
		chartShortcut.setOnMouseClicked(e -> {
			toggleChartType();			
		});
		chartShortcut.setOnMouseReleased(e -> {
			if (!chartShortcut.pressed()) {
				return;
			}
			if (e.getButton() == MouseButton.SECONDARY) {
				Stage s = new Stage();
				if (Main.icon() != null) {
					s.getIcons().add(Main.icon());
				}
				s.setTitle(data.name());
				ChartPane cpane = new ChartPane(s, c.width(), c.height(), data, replayMode, mr);			
				Scene scene = new Scene(cpane);
				scene.addEventFilter(KeyEvent.ANY, ev -> cpane.getChart().canvasEventFilter().canvasEventFilter(ev));
				s.setScene(scene);
				s.show();
			}
			if (e.getButton() == MouseButton.MIDDLE) {
				Chart.toggleDarkMode();
			}
		});
		chartShortcut.setOnMouseDragged(e -> {		
			if (!chartShortcut.onNode(e.getX(), e.getY())) {
				chartShortcut.setPressed(false);
				chartShortcut.setHover(false);
			}
		});
		dateMargin = new DateMargin(this);
		
		chartNode = new TNode<ICanvasNode>(this, sceneGraph.root());
		sceneGraph.addNode(chartNode);		
		sceneGraph.addNode(new TNode<ICanvasNode>(dateMargin, chartNode));	
		nodeMan = new NodeManager();
		nodeManNode = new TNode<ICanvasNode>(nodeMan, chartNode);
		sceneGraph.addNode(nodeManNode);	
		addTimeframeIsland();
		ctsNode = new TNode<ICanvasNode>(chartShortcut, chartNode);
		sceneGraph.addNode(ctsNode);
		
		crossHair = new CrossHair(this);		
		x.set(CHT_MARGIN);
		y.set(CHT_MARGIN);
		width.set(c.width() - c.priceMargin().width() - CHT_MARGIN);
		height.set(c.height() - Chart.HSB_HEIGHT - CHT_MARGIN*2);
		candlestickWidth = width.get() * CNDL_WDTH_COEF;
		candlestickSpacing = candlestickWidth * CNDL_SPAC_COEF;
		numCandlesticks = (int)(width.get() / (candlestickWidth + candlestickSpacing));
		chtDataMargin = CHT_MARGIN + fontSize;
		setEventHandlers();		
		thp = new TradeHistoryPlotter(this);
		setOnKeyPressed(e -> {
			c.hsb().onKeyPressed(e);
		});		
	}	
	
	public NodeManager nodeMan() {
		return nodeMan;
	}
	
	private void addTimeframeIsland() {
		tfi = new NodeIsland(gc, "TIMEFRAMES", CHT_MARGIN*2, CHT_MARGIN*3 + fontSize, 400, false, nodeMan, CHT_MARGIN*2, width.get(), CHT_MARGIN*2, height.get(), null);		
		if (!drawTFI.get()) {
			nodeMan.removeNode(tfi.nodeMan());
		}
	}
	
	public NodeIsland timeframeIsland() {
		return tfi;
	}	
	
	public ReadOnlyBooleanProperty drawTFI() {
		return ReadOnlyBooleanProperty.readOnlyBooleanProperty(drawTFI);
	}
	
	public void resetTFIPos() {
		tfi.setX(CHT_MARGIN*2);
		if (replayMode) {
			tfi.setY(CHT_MARGIN*3 + fontSize + CHT_MARGIN + 30);
		} else {
			tfi.setY(CHT_MARGIN*3 + fontSize);
		}		
		mrnDragged = false;
	}
	
	public void updateTFIXVars() {
		tfi.setMaxX(width.get());
	}
	
	public void updateTFIYVars() {
		tfi.setMaxY(height.get());
	}
	
	public void toggleTFShortcut() {
		drawTFI.set(!drawTFI.get());
		if (replayMode) {
			return;
		}
		if (drawTFI.get()) {
			nodeMan.addNode(tfi.nodeMan());
		} else {
			nodeMan.removeNode(tfi.nodeMan());
		}
	}
	
	public void initHst() {
		hst = null;
		FileChooser fc = new FileChooser();
		fc.setInitialDirectory(new File("./"));
		fc.setTitle("Select History File");
		File file = fc.showOpenDialog(null);
		if (lhst != null) {
			lhst.stop();
		}
		lhst = new LoadingHistory(this);
		lhst.loadApproxHistory(file, data.tickData());
	}
	
	public void setHistory(ArrayList<ITradeHistory> hst) {
		this.hst = hst;
		hst.sort(new TradeHistoryComparator());
	}
	
	public TNode<ICanvasNode> chartNode() {
		return chartNode;
	}
	
	public LoadingHistory loadingHistory() {
		return lhst;
	}
	
	public ReadOnlyBooleanProperty plotHst() {
		return plotHst;
	}
	
	public Chart chart() {
		return c;
	}
	
	public void toggleHst() {
		plotHst.set(!plotHst.get());;
	}
	
	public CanvasButton chartShortcut() {
		return chartShortcut;
	}
	
	public ChartButtonVanGoghs chartButtonVanGoghs() {
		return cbvg;
	}
	
	public void setChtDataMargin(double chtDataMargin) {
		this.chtDataMargin = chtDataMargin;
	}
	
	private void setEventHandlers() {
		setOnMouseDragged(e -> onMouseDragged(e));
		setOnMouseEntered(e -> onMouseEntered(e));
		setOnMouseExited(e -> onMouseExited(e));
		setOnMousePressed(e -> onMousePressed(e));
		setOnMouseReleased(e -> onMouseReleased(e));
		setOnMouseMoved(e -> onMouseMoved(e));
		setOnScroll(e -> onScroll(e));
	}
	
	public ReadOnlyBooleanProperty skipDraw() {
		return ReadOnlyBooleanProperty.readOnlyBooleanProperty(skipDraw);
	}
	
	public void toggleSkipDraw() {
		skipDraw.set(!skipDraw.get());
	}
	
	public void setSkipDraw(boolean skipDraw) {
		this.skipDraw.set(skipDraw);
	}
	
	public static ReadOnlyBooleanProperty drawCrosshair() {
		return ReadOnlyBooleanProperty.readOnlyBooleanProperty(drawCrosshair);
	}
	
	public static void toggleDrawCrosshair() {
		drawCrosshair.set(!drawCrosshair.get());
	}
	
	public static void setDrawCrosshair(boolean drawCrosshair) {
		ChartNode.drawCrosshair.set(drawCrosshair);
	}
	
	public void toggleChartTypeShortcut() {
		drawChartShortcut.set(!drawChartShortcut.get());
		if (drawChartShortcut.get()) {
			c.sceneGraph().addNode(ctsNode);
		} else {
			c.sceneGraph().removeNode(ctsNode);
		}
	}
	
	public Dataset data() {
		return data;
	}
	
	public double range() {
		return range;
	}
	
	public double lowest() {
		return lowest;
	}
	
	public double highest() {
		return highest;
	}
	
	public int startIndex() {
		return startIndex;
	}
	
	public int endIndex() {
		return endIndex;
	}
	
	public double chtDataMargin() {
		return chtDataMargin;
	}

	public double dataMarginTickSize() {
		return dataMarginTickSize;
	}
	
	public double candlestickWidth() {
		return candlestickWidth;
	}
	
	public double candlestickSpacing() {
		return candlestickSpacing;
	}
	
	public Dataset.Candlestick lastReplayCandlestick() {
		return lastReplayCandlestick;
	}
	
	public String name() {
		return data.name();
	}
	
	public int numDataPoints() {
		return numDataPoints;
	}
	
	public int numCandlesticks() {
		return numCandlesticks;
	}
	
	public ReadOnlyBooleanProperty drawChartShortcut() {
		return  ReadOnlyBooleanProperty.readOnlyBooleanProperty(drawChartShortcut);
	}
	
	public Timeframe timeframe() {
		return tf;
	}
	
	public void setTimeframe(Timeframe tf) {
		int tickIndex;
		if (this.tf.base() && !drawCandlesticks.get()) {
			tickIndex = startIndex;
		} else {
			tickIndex = this.tf.data().get(startIndex).firstTickIndex();
		}	
		if (tf.base() && !drawCandlesticks.get()) {
			startIndex = tickIndex;
		} else {
			startIndex = tf.getIndexContaining(tickIndex);
		}		
		this.tf = tf;
		setHSBPos();
		tfChanged = true;		
		if (focusedChart.get()) {
			CrossHair.setTickBased(tf.tickBased());
		}
	}
	
	private void setHSBPos() {
		double newHSBPos;
		if (drawCandlesticks.get() || !tf.base()) {
			newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex / (tf.size(replayMode, false) - numCandlesticks * END_MARGIN_COEF));			
		} else {
			newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex / (tf.size(replayMode, true) - numDataPoints * END_MARGIN_COEF));
		}
		c.hsb().setPosition(newHSBPos, false);	
		if (newHSBPos < CHT_MARGIN + width.get() - Chart.HSB_WIDTH) {
			keepStartIndex = true;
		} else {
			keepStartIndex = false;
		}
	}
	
	public void enableReplayMode(MarketReplay mr) {
		if (!this.replayMode) {
			this.replayMode = true;
			this.mr = mr;
			mrn = new MarketReplayNode(true, this, mr, gc, c.stage(), CHT_MARGIN * 2, height.get() - fontSize - 100, 399, 100, null, true, CHT_MARGIN*2, -CHT_MARGIN + width.get(), CHT_MARGIN*2, -CHT_MARGIN + height.get());
			mrn.setOnMouseDragged(e -> {
				mrn.defaultOnMouseDragged(e);
				mrnDragged = true;
			});
			mrn.setDraggable(true);			
			
			LinkedList<ICanvasNode> nodes = nodeMan.nodes();
			nodeMan = new NodeManager();	
			Iterator<ICanvasNode> i = nodes.iterator();
			while (i.hasNext()) {
				nodeMan.addNode(i.next());
			}
			if (drawTFI.get()) {
				nodeMan.removeNode(tfi.nodeMan());
			}
			c.sceneGraph().removeNode(nodeManNode);
			nodeManNode = new TNode<ICanvasNode>(nodeMan, chartNode);
			c.sceneGraph().addNode(nodeManNode);	
			
			cmrb = new ChartMarketReplayButtons(this, mr, cbvg);
			
			initPendingTrades();
			drawMRN.set(true);
			mr.addChart(this);
			c.menu().chartFunctionsMenu().generalFunctionstab().setReplayMode(true);
			tfi.setY(tfi.y() + CHT_MARGIN + 30);	
			
			if (drawChartShortcut.get()) {
				c.sceneGraph().removeNode(ctsNode);
			}
			ctsNode = new TNode<ICanvasNode>(chartShortcut, chartNode);
			c.sceneGraph().addNode(ctsNode);
						
			cmrb.disableButtons();
		}
	}
	
	public void initPendingTrades() {
		if (replayMode) {
			for (PendingTrade pt : mr.pendingTrades()) {
				cmrb.addPenTradePair(new PendingTradePair(pt, this));
			}
		}
	}
	
	public MarketReplay marketReplay() {
		return mr;
	}
	
	public ChartMarketReplayButtons tradeButtons() {
		return cmrb;
	}
	
	public void disableReplayMode() {
		if (this.replayMode) {
			replayMode = false;
			mr.removeChart(this);
			cmrb = null;
			mr = null;
			mrn = null;
			c.menu().chartFunctionsMenu().generalFunctionstab().setReplayMode(false);
		}
	}
	
	public boolean replayMode() {
		return this.replayMode;
	}
	
	public void setKeepStartIndex(boolean keepStartIndex) {
		this.keepStartIndex = keepStartIndex;
	}
	
	public boolean keepStartIndex() {
		return this.keepStartIndex;
	}
	
	public void setStartIndex(int startIndex) {
		if (startIndex < 0) {
			this.startIndex = 0;
			return;
		}
		if (drawCandlesticks.get() && startIndex >= tf.size(replayMode, false)) {
			this.startIndex = tf.size(replayMode, false) - 1;
			return;
		}
		if (!drawCandlesticks.get() && startIndex >= tf.size(replayMode, true)) {
			this.startIndex = tf.size(replayMode, true) - 1;
			return;
		}
		this.startIndex = startIndex;
	}
	
	public boolean endMargin() {
		return this.endMargin;
	}
	
	public double xDiff() {
		return this.xDiff;
	}
	
	public static boolean onSomeChart(String name) {
		for (Chart c : Chart.charts()) {
			if (c.chartNode().focusedChart().get() && c.chartNode().name().equals(name)) {
				return true;
			}
		}
		return false;
	}
	
	public void onMouseExited(MouseEvent e) {			
		c.stage().getScene().cursorProperty().set(Cursor.DEFAULT);
		if (replayMode) {
			if (!onPendingButtonArea(e.getX(), e.getY())) {				
				cmrb.disablePendingOrderButtons();
				setFocusedChart(false);
			}
		} else {
			setFocusedChart(false);
		}
	}
	
	private boolean onPendingButtonArea(double x, double y) {
		if (y < CHT_MARGIN || y > CHT_MARGIN + height.get()) {
			return false;
		}
		if (x < CHT_MARGIN + width.get() - (fontSize*4+6)*2 || x > CHT_MARGIN + width.get()) {
			return false;
		}
		return true;
	}
	
	public void onMouseEntered(MouseEvent e) {
		setFocusedChart(true);
		CrossHair.setTickBased(drawCandlesticks.get());
		CrossHair.setDateIndex(0);
		CrossHair.setName(data.name());
		CrossHair.setX(e.getX());
		CrossHair.setY(e.getY());
	}
	
	public void onMouseMoved(MouseEvent e) {
		if (CrossHair.dateIndex().get() >= tf.size(replayMode, false) && drawCandlesticks.get()) {
			CrossHair.setDateIndex(0);
		}		
		CrossHair.setX(e.getX());
		CrossHair.setY(e.getY());
		CrossHair.setPrice(yCoordToPrice(e.getY()));
		if (replayMode) {
			cmrb.enablePendingOrderButtons();
		}
		if (!onChart(e.getX(), e.getY())) {
			measuring = false;
			setFocusedChart(false);
		} else {
			setFocusedChart(true);
		}	
	}	
	
	public void onMousePressed(MouseEvent e) {		
		if (e.getButton() == MouseButton.MIDDLE) {
			if (lineHighlighted != -1) {
				data.lines().remove(lineHighlighted);
				lineHighlighted = -1;
			} else if (onChart(e.getX(), e.getY())) {
				data.lines().add(new Line(roundToNearestTick(CrossHair.price())));
			}
		} else if (e.getButton() == MouseButton.SECONDARY) {			
			startX = e.getX();
			startY = e.getY();
		} else if (e.isPrimaryButtonDown()) {
			if (onChart(e.getX(), e.getY())) {
				chartInitPos = e.getX();							
				double price = ((((height.get() - (chtDataMargin*2)) - (e.getY() - ChartNode.CHT_MARGIN - chtDataMargin)) / (double)(height.get() - (chtDataMargin*2))) * range) + lowest;
				double upperPrice = ((((height.get() - (chtDataMargin*2)) - (e.getY() - LINE_PRESS_MARGIN - ChartNode.CHT_MARGIN - chtDataMargin)) / (double)(height.get() - (chtDataMargin*2))) * range) + lowest;
				double lowerPrice = ((((height.get() - (chtDataMargin*2)) - (e.getY() + LINE_PRESS_MARGIN - ChartNode.CHT_MARGIN - chtDataMargin)) / (double)(height.get() - (chtDataMargin*2))) * range) + lowest;
				int i = -1;
				int j = 0;
				double minDiff = Double.MAX_VALUE;
				int lh = lineHighlighted;
				lineHighlighted = -1;
				for (Line l : data.lines()) {
					double diff = Math.abs(price - l.price());
					if (l.price() >= lowerPrice && l.price() <= upperPrice && diff < minDiff) {
						i = j;						
						minDiff = diff;
					}
					l.setHighlighted(false);					
					j++;
				}
				if (i != -1) {
					data.lines().get(i).setHighlighted(true);
					lineHighlighted = i;
					if (i == lh) {
						lineDragging = true;
					}
				}
				if (i != lh) {
					lineDragging = false;
				}
			}
		} 					
	}
		
	public void onMouseReleased(MouseEvent e) {
		if (measuring) {
			measuring = false;					
			c.stage().getScene().cursorProperty().set(Cursor.DEFAULT);
			if (replayMode && measuringRisk) {
				cmrb.measuringComplete(measuredRisk);
			}
		} 		
		lineDragging = false;
		dragDiffAccum = 0;
	}
	
	public void onMouseDragged(MouseEvent e) {			
		if (lineDragging) {
			double price = roundToNearestTick(((((height.get() - (chtDataMargin*2)) - (e.getY() - ChartNode.CHT_MARGIN - chtDataMargin)) / (double)(height.get() - (chtDataMargin*2))) * range) + lowest); 
			data.lines().get(lineHighlighted).setPrice(price);
		}
		if (e.getButton() == MouseButton.SECONDARY) {
			c.stage().getScene().cursorProperty().set(Cursor.CROSSHAIR);
			measuring = true;
			endX = e.getX();
			endY = e.getY();
		}		
		if (!lineDragging && !measuring && e.isPrimaryButtonDown()) {
			double posDiff = e.getX() - chartInitPos;
			double newHSBPos = c.hsb().x();					
			int diff;
			dragDiffAccum += posDiff;			
			if (drawCandlesticks.get() || !tf.base()) {
				diff = (int)(dragDiffAccum / (candlestickWidth + candlestickSpacing));
				if (diff != 0) {
					startIndex = startIndex - diff;
					checkStartIndex();
					newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex /(tf.size(replayMode, false) - numCandlesticks * END_MARGIN_COEF));
					dragDiffAccum = 0;
				}
			} else {				
				diff = (int)(dragDiffAccum / xDiff);	
				if (diff != 0) {
					startIndex = startIndex - diff;
					checkStartIndex();
					newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex /(tf.size(replayMode, true) - numDataPoints * END_MARGIN_COEF));
					dragDiffAccum = 0;
				}
			}
			if (dragDiffAccum == 0 && posDiff != 0) {
				if (newHSBPos < CHT_MARGIN + width.get() - Chart.HSB_WIDTH) {
					keepStartIndex = true;
				} else {
					keepStartIndex = false;
				}
				c.hsb().setPosition(newHSBPos, false);
			}
		}
		chartInitPos = e.getX();
		onMouseMoved(e);
	}
	
	private void checkStartIndex() {
		if (startIndex < 0) {
			startIndex = 0;
		}
		int size;
		if (drawCandlesticks.get() || !tf.base()) {
			size = tf.size(replayMode, false);	
		} else {
			size = tf.size(replayMode, true);
		}
		if (startIndex >= size) {
			startIndex = size - 1;
		}
	}
	
	public void zoomCandlesticks(double delta, boolean scroll) {
		double multiplier = 1.005;
		boolean customSI = false;
		int size = tf.size(replayMode, false);
		if (scroll) {
			multiplier = 1.05;
		}
		if (delta > 0) {
			if ((int)(numCandlesticks * 0.999 * (1 / multiplier)) - 1 >= 10) {
				numCandlesticks = (int)(numCandlesticks * 0.999 * (1 / multiplier)) - 1;
				setCandleStickVars(numCandlesticks);
			} else {
				return;
			}
		} else if (delta < 0) {
			if ((int)(numCandlesticks * 1.001 * multiplier) + 1 <= size - 5) {
				numCandlesticks = (int)(numCandlesticks * 1.001 * multiplier) + 1;
				setCandleStickVars(numCandlesticks);
			} else {
				return;
			}
		}
		double newHSBPos;
		if (replayMode) {
			if (mr.live().get() && !mr.paused().get() || endIndex >= size - 1) {
				newHSBPos = Double.MAX_VALUE;
			} else {
				startIndex = endIndex - numCandlesticks;
				customSI = true;
				if (startIndex < 0) {
					startIndex = 0;
				}
				newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex /(size - numCandlesticks * END_MARGIN_COEF));
			}
		} else { 
			newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex /(size - numCandlesticks * END_MARGIN_COEF));
		}
		if (newHSBPos < CHT_MARGIN + width.get() - Chart.HSB_WIDTH || customSI) {
			keepStartIndex = true;
		} else {
			keepStartIndex = false;
		}
		c.hsb().setPosition(newHSBPos, false);
	}
	
	public void zoomTicks(double delta, boolean scroll) {
		double multiplier = 1.01;
		boolean customSI = false;
		int size = tf.size(replayMode, true);
		if (scroll) {
			multiplier = 1.05;
		}
		if (delta > 0) {
			setNumDataPoints((int)(numDataPoints * 0.99 * (1 / multiplier)));
		} else if (delta < 0) {
			setNumDataPoints((int)(numDataPoints * 1.01 * multiplier));
		}
		double xDiff = width.get() / (double)numDataPoints;
		if (xDiff * (size - 1) < width.get()) {
			setNumDataPoints(size - 1);
		} else if (numDataPoints < 100) {
			setNumDataPoints(100);
		}
		double newHSBPos;
		if (replayMode) {
			if (mr.live().get() && !mr.paused().get() || endIndex >= size - 1) {
				newHSBPos = Double.MAX_VALUE;
			} else {
				startIndex = endIndex - numDataPoints;
				customSI = true;
				if (startIndex < 0) {
					startIndex = 0;
				}
				newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex /(size - numDataPoints * END_MARGIN_COEF));				
			}
		} else {
			newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex /(size - numDataPoints * END_MARGIN_COEF));
		}
		if (newHSBPos < CHT_MARGIN + width.get() - Chart.HSB_WIDTH || customSI) {
			keepStartIndex = true;
		} else {
			keepStartIndex = false;
		}
		c.hsb().setPosition(newHSBPos, false);
	}
	
	public void onScroll(ScrollEvent e) {	
		if (drawCandlesticks.get() || !tf.base()) {
			zoomCandlesticks(e.getDeltaY(), true);
		} else {
			zoomTicks(e.getDeltaY(), true);
		}
	}		
	
	public boolean onChart(double x, double y) {
		return onNode(x, y);
	}
	
	private void calculateRange() {
		if (drawCandlesticks.get() || !tf.base()) {
			ArrayList<Candlestick> data = tf.data();
			if (drawCandlesticks.get()) {
				lowest = data.get(startIndex).low();
				highest = data.get(startIndex).high();
			} else {
				lowest = data.get(startIndex).price(lineChartDataPoint);
				highest = data.get(startIndex).price(lineChartDataPoint);
			}
			int ei = endIndex;
			boolean considerLast = replayMode && endIndex == tf.size(replayMode, false);
			if (considerLast) {
				ei--;
			}
			for (int i = startIndex; i < ei; i++) {			
				double low;
				double high;	
				if (drawCandlesticks.get()) {
					low = data.get(i).low();
					high = data.get(i).high();	
				} else {
					low = data.get(i).price(lineChartDataPoint);
					high = data.get(i).price(lineChartDataPoint);	
				}
				if (high > highest) {
					highest = high;	
				} 
				if (low < lowest) {					
					lowest = low;	
				}				
			}
			if (considerLast) {
				lastReplayCandlestick = this.data.makeLastReplayCandlestick(data.get(ei).firstTickIndex(), tf.tickBased() || tf.base());
				double low;
				double high;	
				if (drawCandlesticks.get()) {
					low = lastReplayCandlestick.low();
					high = lastReplayCandlestick.high();	
				} else {
					low = lastReplayCandlestick.price(lineChartDataPoint);
					high = lastReplayCandlestick.price(lineChartDataPoint);	
				}
				if (high > highest) {
					highest = high;	
				} 
				if (low < lowest) {					
					lowest = low;
				}
			}
			range = highest - lowest;
		} else {
			lowest = data.tickData().get(startIndex).price();
			highest = data.tickData().get(startIndex).price();	
			for (int i = startIndex; i < endIndex + 1; i++) {			
				double val = data.tickData().get(i).price();
				if (val > highest) {
					highest = val;
				} else if (val < lowest) {
					lowest = val;
				}				
			}								
			range = highest - lowest;
		}				
	}
	
	public double roundToNearestTick(double price) {
		int i = 1;
		if (price < 0) {
			price *= -1;
			i = -1;
		}
		int intPart = (int)price;
		price = price - intPart;
		int pow = (int)Math.pow(10, data.numDecimalPts());
		price *= pow;
		int intTick = (int)(pow * data.tickSize());		
		int quotient = (int)(price / intTick);
		double remainder = price % intTick;		
		if (remainder > intTick / 2.0) {
			return i * Round.round(intPart + (intTick * (quotient + 1)) / (double)pow, data.numDecimalPts() + 1); 
		}
		return i * Round.round(intPart + (intTick * quotient) / (double)pow, data.numDecimalPts() + 1);
	}
	
	private void drawLines() {
		double trueLowest = lowest - dataMarginTickSize;
		double trueHighest = highest + dataMarginTickSize;
		for (Line l : data.lines()) {
			if (l.price() >= trueLowest && l.price() <= trueHighest) {
				double trueRange = trueHighest - trueLowest;
				double y = height.get() + CHT_MARGIN - (((l.price() - trueLowest) / trueRange) * height.get());
				if (l.highlighted()) {
					gc.setFill(Color.RED);
					gc.setStroke(Color.RED);
				} else {
					gc.setFill(Color.GRAY);
					gc.setStroke(Color.GRAY);
				}
				gc.strokeLine(CHT_MARGIN, (int)y + Chart.OFFSET, width.get() + CHT_MARGIN, (int)y + Chart.OFFSET);				
				gc.fillRoundRect(width.get() + CHT_MARGIN, y - fontSize/2, c.priceMargin().width(), fontSize, MiscellaneousSettings.arcW(), MiscellaneousSettings.arcH());
				gc.setFill(Color.WHITE);
				gc.fillText(((Double)(roundToNearestTick(l.price()))).toString(), width.get() + CHT_MARGIN + PriceMargin.EXTRA_SPACE/2, y + fontSize/3, c.priceMargin().width() - PriceMargin.EXTRA_SPACE);
			}
		}		
	}
	
	public void drawCandlestick(Dataset.Candlestick candle, double xPos, double yPos) {
		if (candle.open() < candle.close()) {
			drawUpCandle(candle, xPos, yPos);
		} else if (candle.open() > candle.close()) {
			drawDownCandle(candle, xPos, yPos);
		} else {
			drawDojiCandle(candle, xPos, yPos);
		}
	}
	
	private void drawUpCandle(Dataset.Candlestick candle, double xPos, double yPos) {		
		double xBox = (int)(xPos) + Chart.OFFSET;
		double yBox = (int)(yPos) + Chart.OFFSET;			
		double midX = (int)(xPos + candlestickWidth / 2) + Chart.OFFSET;
		double cWidth = (int)candlestickWidth;
		double cHeight = (int)((candle.close() - candle.open()) / conversionVar);
		double yTopWick = yBox - (candle.high() - candle.close()) / conversionVar;
		double yBottomWick = yBox + (candle.close() - candle.open()) / conversionVar;
		double y2BottomWick = yBox + (candle.close() - candle.low()) / conversionVar;
		if (candlestickWidth <= 1) {
			gc.setStroke(ColourSettings.colour(ColourSettings.ColourIndex.UP_CANDLESTICK_STROKE));
			gc.strokeLine(xBox, yTopWick, xBox, y2BottomWick);
			return;
		}
		gc.setFill(ColourSettings.colour(ColourSettings.ColourIndex.UP_CANDLESTICK_FILL));
		gc.fillRect(xBox, yBox, cWidth, cHeight);
		gc.setStroke(ColourSettings.colour(ColourSettings.ColourIndex.UP_CANDLESTICK_STROKE));
		gc.strokeRect(xBox, yBox, cWidth, cHeight);
		gc.strokeLine(midX, yBox, midX, yTopWick);
		gc.strokeLine(midX, yBottomWick, midX, y2BottomWick);		
	}
	
	private void drawDownCandle(Dataset.Candlestick candle, double xPos, double yPos) {		
		double xBox = (int)(xPos) + Chart.OFFSET;
		double yBox = (int)(yPos) + Chart.OFFSET;			
		double midX = (int)(xPos + candlestickWidth / 2) + Chart.OFFSET;
		double cWidth = (int)candlestickWidth;
		double cHeight = (int)((candle.open() - candle.close()) / conversionVar);
		double yTopWick = yBox - (candle.high() - candle.open()) / conversionVar;
		double yBottomWick = yBox + (candle.open() - candle.close()) / conversionVar;
		double y2BottomWick = yBox + (candle.open() - candle.low()) / conversionVar;
		if (candlestickWidth <= 1) {
			gc.setStroke(ColourSettings.colour(ColourSettings.ColourIndex.DOWN_CANDLESTICK_STROKE));
			gc.strokeLine(xBox, yTopWick, xBox, y2BottomWick);
			return;
		}
		gc.setFill(ColourSettings.colour(ColourSettings.ColourIndex.DOWN_CANDLESTICK_FILL));
		gc.fillRect(xBox, yBox, cWidth, cHeight);
		gc.setStroke(ColourSettings.colour(ColourSettings.ColourIndex.DOWN_CANDLESTICK_STROKE));
		gc.strokeRect(xBox, yBox, cWidth, cHeight);
		gc.strokeLine(midX, yBox, midX, yTopWick);
		gc.strokeLine(midX, yBottomWick, midX, y2BottomWick);		
	}
	
	private void drawDojiCandle(Dataset.Candlestick candle, double xPos, double yPos) {
		if (Chart.darkMode().get()) {
			gc.setStroke(Color.WHITE);
		} else {
			gc.setStroke(Color.BLACK);
		}
		double xDoji = (int)(xPos) + Chart.OFFSET;
		double yDoji = (int)(yPos) + Chart.OFFSET;			
		double x2Doji = xPos + candlestickWidth;
		double midX = (int)(xPos + candlestickWidth / 2) + Chart.OFFSET;
		double yWick = yDoji - (candle.high() - candle.open()) / conversionVar;
		double y2Wick = yDoji + (candle.open() - candle.low()) / conversionVar;
		if (candlestickWidth <= 1) {
			gc.strokeLine(xDoji, yWick, xDoji, y2Wick);
			return;
		}
		gc.strokeLine(xDoji, yDoji, x2Doji, yDoji);
		gc.strokeLine(midX, yWick, midX, y2Wick);
	}
	
	private void calculateIndices() {
		if (drawCandlesticks.get() || !tf.base()) {
			int size = tf.size(replayMode, false);			
			if (!keepStartIndex || tfChanged) {
				if (size < numCandlesticks * END_MARGIN_COEF) {
					startIndex = 0;
				} else {					
					startIndex = (int)((c.hsb().x() / (width.get() + CHT_MARGIN - Chart.HSB_WIDTH)) * (size - numCandlesticks * END_MARGIN_COEF));
				}
			}
			endIndex = startIndex + numCandlesticks;
			if (endIndex > size) {
				endIndex = size;
			}
		} else {
			int size = tf.size(replayMode, true);
			if (!keepStartIndex || tfChanged) {
				if (size < (numDataPoints - 1) * END_MARGIN_COEF) {
					startIndex = 0;
				} else {
					startIndex = (int)((c.hsb().x() / (width.get() + CHT_MARGIN - Chart.HSB_WIDTH)) * (size - (numDataPoints - 1) * END_MARGIN_COEF));
				}
			}
			endIndex = startIndex + numDataPoints;
			if (endIndex >= size) {
				endIndex = size - 1;
			}
		}
		tfChanged = false;
	}
	
	private void setPreDrawVars() {
		tickSizeOnChart = (height.get() - chtDataMargin * 2) / (range / data.tickSize());
		dataMarginTickSize = (chtDataMargin / tickSizeOnChart) * data.tickSize();
		conversionVar = data.tickSize() / tickSizeOnChart;	
		if (!drawCandlesticks.get()) {
			if (tf.base()) {
				xDiff = width.get() / (double)numDataPoints;
			} else {
				xDiff = width.get() / (double)(numCandlesticks - 1);
			}
		}
	}
	
	private void drawLineChart() {
		if (tf.base()) {
			ArrayList<DataPair> data = tf.tickData();
			endMargin = false;
			double startY = height.get() - chtDataMargin + CHT_MARGIN - (((data.get(startIndex).price() - lowest) / range) * (height.get() - chtDataMargin * 2));		
			double prevY = startY - ((data.get(startIndex + 1).price() - data.get(startIndex).price()) / conversionVar);
			gc.setStroke(ColourSettings.colour(ColourSettings.ColourIndex.LINE_CHART));
			gc.strokeLine(CHT_MARGIN-Chart.OFFSET, startY, xDiff+CHT_MARGIN-Chart.OFFSET, prevY);		
			for (int i = 1; i < numDataPoints; i++) {
				if (startIndex + i > tf.size(replayMode, true) - 2) {
					endMargin = true;
					break;
				}
				gc.strokeLine((i * xDiff)+CHT_MARGIN-Chart.OFFSET, prevY, ((i + 1) * xDiff)+CHT_MARGIN-Chart.OFFSET, prevY - ((data.get(startIndex + i + 1).price() - data.get(startIndex + i).price()) / conversionVar));
				prevY = prevY - ((data.get(startIndex + i + 1).price() - data.get(startIndex + i).price()) / conversionVar);	
			}
		} else {
			drawLineChartFromCandles();
		}		
	}
	
	private void drawLineChartFromCandles() {
		if (startIndex + 1 >= tf.size(replayMode, false)) {
			return;
		}
		ArrayList<Candlestick> data = tf.data();
		endMargin = false;
		double startY = height.get() - chtDataMargin + CHT_MARGIN - (((data.get(startIndex).price(lineChartDataPoint) - lowest) / range) * (height.get() - chtDataMargin * 2));		
		double prevY = startY - ((data.get(startIndex + 1).price(lineChartDataPoint) - data.get(startIndex).price(lineChartDataPoint)) / conversionVar);
		gc.setStroke(ColourSettings.colour(ColourSettings.ColourIndex.LINE_CHART));
		gc.strokeLine(CHT_MARGIN-Chart.OFFSET, startY, xDiff+CHT_MARGIN-Chart.OFFSET, prevY);		
		for (int i = 1; i < numCandlesticks - 1; i++) {
			if (startIndex + i > tf.size(this.replayMode, false) - 2) {
				endMargin = true;
				break;
			}
			if (replayMode && startIndex + i > tf.size(true, false) - 3) {
				lastCandlestick = lastReplayCandlestick;
			} else {
				lastCandlestick = data.get(startIndex + i + 1);
			}
			gc.strokeLine((i * xDiff)+CHT_MARGIN-Chart.OFFSET, prevY, ((i + 1) * xDiff)+CHT_MARGIN-Chart.OFFSET, prevY - ((lastCandlestick.price(lineChartDataPoint) - data.get(startIndex + i).price(lineChartDataPoint)) / conversionVar));
			prevY = prevY - ((data.get(startIndex + i + 1).price(lineChartDataPoint) - data.get(startIndex + i).price(lineChartDataPoint)) / conversionVar);	
		}
	}
	
	private void drawCandlestickChart() {
		ArrayList<Candlestick> data = tf.data();
		int size = tf.size(this.replayMode, false);
		endMargin = false;						
		for (int i = 0; i < numCandlesticks; i++) {
			if (startIndex + i > size - 1) {
				endMargin = true;
				break;
			}
			if (replayMode && startIndex + i == size - 1) {
				lastCandlestick = lastReplayCandlestick;
			} else {
				lastCandlestick = data.get(startIndex + i);
			}		
			double yPos;
			double xPos = CHT_MARGIN + (candlestickWidth + candlestickSpacing) * i;
			if (lastCandlestick.open() < lastCandlestick.close()) {
				yPos = ((highest - lastCandlestick.close()) / range) * (height.get() - chtDataMargin * 2) + chtDataMargin + CHT_MARGIN;
			} else {
				yPos = ((highest - lastCandlestick.open()) / range) * (height.get() - chtDataMargin * 2) + chtDataMargin + CHT_MARGIN;
			}
			drawCandlestick(lastCandlestick, xPos, yPos);					
		}
	}
	
	private void drawCurrentPriceBox() {
		int size = data.tickDataSize(replayMode).get();
		if (size < 2) {
			return;
		}
		double price = data.tickData().get(size - 1).price();
		if (price > highest || price < lowest) {
			return;
		}	
		double yPos = ((highest - price) / range) * (height.get() - chtDataMargin * 2) + chtDataMargin + CHT_MARGIN;
		gc.setFill(ColourSettings.colour(ColourIndex.CURRENT_PRICE_LINE));		
		gc.fillRoundRect(width.get() + CHT_MARGIN, (int)(yPos - fontSize/2) + Chart.OFFSET, c.priceMargin().width(), fontSize, MiscellaneousSettings.arcW(), MiscellaneousSettings.arcH());
		gc.setFill(Color.WHITE);
		gc.fillText(((Double)(Round.round(price, data.numDecimalPts()))).toString(), width.get() + CHT_MARGIN + PriceMargin.EXTRA_SPACE/2, yPos + fontSize/3, c.priceMargin().width() - PriceMargin.EXTRA_SPACE);
	}
	
	private void drawCurrentPriceLine() {	
		int size = data.tickDataSize(replayMode).get();
		if (size < 2) {
			return;
		}
		double price = data.tickData().get(size - 1).price();
		if (price > highest || price < lowest) {
			return;
		}		
		double yPos = (int)(((highest - price) / range) * (height.get() - chtDataMargin * 2) + chtDataMargin + CHT_MARGIN) + Chart.OFFSET;
		gc.setStroke(ColourSettings.colour(ColourIndex.CURRENT_PRICE_LINE));
		gc.strokeLine(CHT_MARGIN, yPos,  CHT_MARGIN + width.get(), yPos);	
	}
	
	private void checkDrawLines() {
		if (!data.lines().isEmpty()) {
			drawLines();
		}
	}
	
	private void checkMeasuring() {		
		if (measuring) {
			double startPrice = roundToNearestTick(yCoordToPrice(startY));
			double endPrice = roundToNearestTick(((((height.get() - (chtDataMargin*2)) - (endY - ChartNode.CHT_MARGIN - chtDataMargin)) / (double)(height.get() - (chtDataMargin*2))) * range) + lowest);
			gc.setStroke(ColourSettings.colour(ColourIndex.TEXT_AND_STUFF));
			gc.strokeLine(startX, startY, endX, endY);
			double n100 = Math.abs(endY - startY);
			if (startY < endY) {
				n100 = endY + n100;				
			} else if (endY < startY) {
				n100 = endY - n100;
			} else {
				n100 = -1;
			}
			
			if (n100 != -1) {
				if (n100 > CHT_MARGIN && n100 < CHT_MARGIN + height.get() - fontSize) {
					double ex = endX + 50;
					if (ex >= CHT_MARGIN + width.get()) {
						ex -= 100;
						gc.strokeLine(ex + Chart.OFFSET, n100 + Chart.OFFSET, endX, n100 + Chart.OFFSET);
					} else {
						gc.strokeLine(endX + Chart.OFFSET, n100 + Chart.OFFSET, ex, n100 + Chart.OFFSET);
					}				
				}
			}
			
			double ex = endX;
			double ey = endY;
			DecimalFormat df = new DecimalFormat("#");
			df.setMaximumFractionDigits(data.numDecimalPts());
			measuredRisk = endPrice - startPrice;
			String text = df.format(roundToNearestTick(endPrice - startPrice)) + " from: " + ((Double)startPrice).toString();
			Text t = new Text(text);
			double prc_msrmnt_length = t.getLayoutBounds().getWidth() + 5;
			boolean right = true;
			if (endX > CHT_MARGIN + width.get() - prc_msrmnt_length) {
				ex -= prc_msrmnt_length + 5;
				right = false;
			}
			boolean dropped = false;
			if (endY < CHT_MARGIN + 2 + fontSize) {
				ey += fontSize + 3;
				if (right) {
					dropped = true;
				}
			}
			if (endX > CHT_MARGIN + width.get() - prc_msrmnt_length && dropped && right) {
				ex -= prc_msrmnt_length + 5;
			}
			if (endY >= height.get() + CHT_MARGIN - fontSize) {
				ey = height.get() + CHT_MARGIN - fontSize;
			}
			gc.setFill(ColourSettings.colour(ColourIndex.CURRENT_PRICE_LINE));				
			gc.fillText(text, ex + 1, ey - 2, prc_msrmnt_length);
		}
	}
	
	private void drawTopRightText() {		
		gc.setFill(ColourSettings.colour(ColourIndex.TEXT_AND_STUFF));
		String midDot = " " + (char)183 + " ";
		String tfName;
		if (tf.base()) {
			if (drawCandlesticks.get()) {
				tfName = tf.name().substring(3, 5);
			} else {
				tfName = tf.name().substring(0, 2);
			}
		} else {
			tfName = tf.name();
		}
		if (drawCandlesticks.get()) {						
			String trt1 = data.name() + midDot + tfName;
			gc.fillText(trt1, CHT_MARGIN + INFO_MARGIN, CHT_MARGIN + fontSize);
			boolean useLast = false;
			if (replayMode && (CrossHair.dateIndex().get() == -1 || (!focusedChart.get() && crossHair.ohlc() == null) || CrossHair.dateIndex().get() == data.m1CandlesDataSize(replayMode).get() - 1)) {
				if (lastReplayCandlestick == null) {
					lastReplayCandlestick = this.data.makeLastReplayCandlestick(tf.data().get(endIndex).firstTickIndex(), tf.tickBased() || tf.base());
				}
				crossHair.setOHLC(lastReplayCandlestick);
				useLast = true;
			}
			if (crossHair.ohlc() != null) {				
				String trt2 = crossHair.ohlc();
				Dataset.Candlestick c;
				if (useLast) {
					c = lastReplayCandlestick;
				} else if (focusedChart.get()) {
					c = tf.data().get(CrossHair.dateIndex().get());
				} else {
					c = tf.data().get(crossHair.unfocusedDateIndex().get());
				}
				Text t = new Text(trt1);
				t.setFont(gc.getFont());
				gc.fillText(midDot, CHT_MARGIN + INFO_MARGIN + t.getLayoutBounds().getWidth(), CHT_MARGIN + fontSize);
				t.setText(trt1 + midDot);
				if (c.open() < c.close()) {	
					if (ColourSettings.colour(ColourIndex.UP_CANDLESTICK_FILL).equals(ColourSettings.colour(ColourIndex.DOWN_CANDLESTICK_FILL))) {
						gc.setFill(ColourSettings.colour(ColourIndex.UP_CANDLESTICK_STROKE));
					} else {
						gc.setFill(ColourSettings.colour(ColourIndex.UP_CANDLESTICK_FILL));
					}
				} else if (c.open() > c.close()) {
					if (ColourSettings.colour(ColourIndex.UP_CANDLESTICK_FILL).equals(ColourSettings.colour(ColourIndex.DOWN_CANDLESTICK_FILL))) {
						gc.setFill(ColourSettings.colour(ColourIndex.DOWN_CANDLESTICK_STROKE));
					} else {
						gc.setFill(ColourSettings.colour(ColourIndex.DOWN_CANDLESTICK_FILL));
					}
				}				
				gc.fillText(trt2, CHT_MARGIN + INFO_MARGIN + t.getLayoutBounds().getWidth(), CHT_MARGIN + fontSize);
			}			
		} else {
			gc.fillText(data.name() + midDot + tfName, CHT_MARGIN + INFO_MARGIN, CHT_MARGIN + fontSize);
		}
		crossHair.resetOHLC();
	}
	
	public double yCoordToPrice(double y) {
		return ((((height.get() - (chtDataMargin*2)) - (y - CHT_MARGIN - chtDataMargin)) / (double)(height.get() - (chtDataMargin*2))) * range) + lowest;
	}
	
	public double priceToYCoord(double price) {
		return ((highest + dataMarginTickSize - price) / (range + dataMarginTickSize * 2)) * height.get() + CHT_MARGIN;
	}
	
	private void checkTF() {
		if (tf == null) {
			setTimeframe(data.getTimeframe(Dataset.BASE_TF_NAME));
		}
	}
	
	private void drawUI() {	
		long b = 0;
		if (printSpeed) {
			b = System.nanoTime();
		}	
		checkTF();
		calculateIndices();
		c.hsb().draw();
		calculateRange();
		setPreDrawVars();			
		c.priceMargin().draw();		
		checkDrawLines();	
		if (drawCrosshair.get()) {
			crossHair.drawCrossHair();
		}
		if (drawCandlesticks.get()) {
			drawCandlestickChart();
		} else {		
			drawLineChart();
		}
		drawTopRightText();
		if (plotHst.get()) {
			if (replayMode) {
				thp.plotHistory(Trade.history(data.name()));
			} else if (hst != null) {
				thp.plotHistory(hst);
			}
		}										
		checkMeasuring();	
		if (drawChartShortcut.get()) {
			chartShortcut.draw();
		}
		if (replayMode) {					
			drawCurrentPriceLine();
			drawCurrentPriceBox();
			cmrb.draw();
		}
		nodeMan.draw();		
		if (printSpeed) {
			double tm = (System.nanoTime() - b) / 1000000000.0;
			t += tm;
			c2++;
			System.out.printf("REDRAW\ttime: %f\tave: %f\trange: %d\n", tm, t/c2, endIndex - startIndex);
		}
	}
	
	public void drawChart() {		
		if (Platform.isFxApplicationThread()) {
			drawUI();
		} else {
			Platform.runLater(() -> {				
				drawUI();
			});
		}
	}
	
	@Override
	public void draw() {
		c.draw();
	}
	
	public MarketReplay mr() {
		return mr;
	}
	
	public MarketReplayNode mrn() {
		return mrn;
	}

	public ReadOnlyBooleanProperty drawMRN() {
		return ReadOnlyBooleanProperty.readOnlyBooleanProperty(drawMRN);
	}
	
	public void resetMRNPos() {
		mrn.setX(CHT_MARGIN*2);
		mrn.setY(height.get() - 100 - fontSize);
		mrnDragged = false;
	}
	
	public void updateMRNXVars() {
		if (replayMode) {
			mrn.setMaxX(-CHT_MARGIN + width.get());
		}
	}
	
	public void updateMRNYVars() {
		if (replayMode) {
			mrn.setMaxY(-CHT_MARGIN + height.get());
			if (!mrnDragged) {
				mrn.setY(height.get() - 100 - fontSize);
			}
		}	
	}
	
	public void toggleMRNShortcut() {
		drawMRN.set(!drawMRN.get());
	}
	
	public void setNumDataPoints(int numDataPoints) {	
		this.numDataPoints = numDataPoints;
		t = 0;
		c2 = 0;
	}	
	
	public void setCandleStickVars(int numCandlesticks) {	
		candlestickWidth = (width.get() / numCandlesticks) / (1 + CNDL_SPAC_COEF);
		candlestickSpacing = candlestickWidth * CNDL_SPAC_COEF;
		t = 0;
		c2 = 0;
	}	
	
	public ReadOnlyBooleanProperty drawCandlesticks() {
		return BooleanProperty.readOnlyBooleanProperty(drawCandlesticks);
	}
	
	public ReadOnlyBooleanProperty focusedChart() {
		return BooleanProperty.readOnlyBooleanProperty(focusedChart);		
	}
	
	public void setFocusedChart(boolean focusedChart) {
		this.focusedChart.set(focusedChart);
		if (focusedChart) {
			for (Chart c : Chart.charts()) {
				if (!c.chartNode().equals(this)) {
					c.chartNode().setFocusedChart(false);
				}
			}
			int i = Chart.charts().indexOf(c);
			Chart c = Chart.charts().getFirst();
			Chart.charts().set(i, c);
			Chart.charts().set(0, this.c);
		}
	}
	
	public double tickSizeOnChart() {
		return tickSizeOnChart;
	}
	
	public double fontSize() {
		return this.fontSize;
	}
	
	public void toggleChartType() {
		if (!tf.base()) {
			drawCandlesticks.set(!drawCandlesticks.get());
			return;
		}
		double newHSBPos;
		if (drawCandlesticks.get()) {
			drawCandlesticks.set(false);
			CrossHair.setDateIndex(0);
			if (replayMode) {
				if (endIndex >= tf.size(replayMode, false)) {
					startIndex = tf.size(replayMode, true) - numDataPoints;
				} else {
					startIndex = tf.data().get(endIndex).firstTickIndex() - 1 - numDataPoints;
				}
				if (startIndex < 0) {
					startIndex = 0;
				}
			} else {
				startIndex = tf.data().get(startIndex).firstTickIndex();
			}
			newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex / (tf.size(replayMode, true) - numDataPoints * END_MARGIN_COEF));
			c.hsb().setPosition(newHSBPos, false);				
		} else {
			if (tf.data().isEmpty()) {
				return;
			}
			drawCandlesticks.set(true);		
			CrossHair.setDateIndex(0);
			if (replayMode) {
				if (endIndex >= tf.size(replayMode, true)) {
					startIndex = tf.size(replayMode, false) - numCandlesticks;
				} else {
					startIndex = tf.tickData().get(endIndex).candleIndex() + 1 - numCandlesticks;
				}
				if (startIndex < 0) {
					startIndex = 0;
				}
			} else {
				startIndex = tf.tickData().get(startIndex).candleIndex();
			}
			newHSBPos = (CHT_MARGIN + width.get() - Chart.HSB_WIDTH) * ((double)startIndex / (tf.size(replayMode, false) - numCandlesticks * END_MARGIN_COEF));
			c.hsb().setPosition(newHSBPos, false);				
		}
		if (newHSBPos < CHT_MARGIN + width.get() - Chart.HSB_WIDTH) {
			keepStartIndex = true;
		} else {
			keepStartIndex = false;
		}
	}
	
	public boolean measuringRisk() {
		return measuringRisk;
	}
	
	public void setMeasuringRisk(boolean measuringRisk) {
		this.measuringRisk = measuringRisk;
	}
	
	public double measuredRisk() {
		return measuredRisk;
	}
		
	@Override
	public void setFocused(boolean focused) {
		if (!measuringRisk) {
			this.focused.set(focused);
			if (replayMode) {
				cmrb.hideTradeSizeCalc();
			}
		} else {
			this.focused.set(focused);
		}
	}
}