package com.github._7000toni.auto.canvasnode;
import com.github._7000toni.auto.tree.TNode;

import javafx.event.Event;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;

public class CanvasEventFilter {
	private ICanvasWindow cw;
	
	public CanvasEventFilter(ICanvasWindow cw) {
		this.cw = cw;
	}
	
	public void canvasEventFilter(Event e) {
		TNode<ICanvasNode> currentNode = null;
		MouseEvent me = null;
		ScrollEvent se = null;
		ICanvasNode cn = null;
		cw.varLock().lock();
		try {
			for (TNode<ICanvasNode> t : cw.sceneGraph().postOrderArray()) {	
				cn = t.element();
				if (e instanceof MouseEvent) {
					me = (MouseEvent)e;					
					if (!cn.onNode(me.getX(), me.getY()) && !cw.dragging() || !cn.enabled()) {
						continue;
					}		
					if (!cw.dragging()) {
						currentNode = t;
					} else {
						currentNode = cw.lastNode();
						cn = currentNode.element();
					}					
					break;
				} else if (e instanceof ScrollEvent) {
					se = (ScrollEvent)e;
					if (!cn.onNode(se.getX(), se.getY()) || !cn.enabled()) {
						continue;
					}
					currentNode = t;
					break;
				} else if (e instanceof KeyEvent) {
					if (!cn.focused() || !cn.enabled()) {
						continue;
					}
					currentNode = t;
					break;
				}
			}	
		} finally {
			cw.varLock().unlock();
		}
		executeCallback(e, currentNode, cn);
		cw.varLock().lock();
		try {
			if (me != null) {
				if (currentNode != null && !currentNode.equals(cw.lastNode())) {
					cw.setLastNode(currentNode);
				} else if (!cw.onWindow(me.getX(), me.getY()) && !cw.dragging()) {
					cw.sceneGraph().root().element().onMouseExited(me);
					cw.setLastNode(null);
				}
			}
		} finally {
			cw.varLock().unlock();
		}
		cw.draw();
	}
	
	private void executeCallback(Event e, TNode<ICanvasNode> currentNode, ICanvasNode cn) {
		MouseEvent me = null;
		ScrollEvent se = null;
		KeyEvent ke = null;
		if (e instanceof MouseEvent) {
			me = (MouseEvent)e;	
			if (cw.lastNode() != null && !currentNode.element().equals(cw.lastNode().element())) {	
				cw.lastNode().element().onMouseExited(me);
				cn.onMouseEntered(me);						
			}
			if (e.getEventType() == MouseEvent.MOUSE_DRAGGED) {	
				cn.onMouseDragged(me);						
				cw.setDragging(true);
			} else if (e.getEventType() == MouseEvent.MOUSE_PRESSED) {
				if (cw.lastFocused() == null) {
					cn.setFocused(true);
					cw.setLastFocused(cn);
				} else if (cw.lastFocused() != null && !cw.lastFocused().equals(cn)) {
					cw.lastFocused().setFocused(false);
					cn.setFocused(true);
					cw.setLastFocused(cn);
				}	
				cn.onMousePressed(me);
			} else if (e.getEventType() == MouseEvent.MOUSE_RELEASED) {						
				cn.onMouseReleased(me);
				cw.setDragging(false);
			} else if (e.getEventType() == MouseEvent.MOUSE_CLICKED) {																	
				cn.onMouseClicked(me);
			} else if (e.getEventType() == MouseEvent.MOUSE_MOVED) {
				cn.onMouseMoved(me);
			} else if (e.getEventType() == MouseEvent.MOUSE_EXITED) {
				cn.onMouseExited(me);
			}
		} else if (e instanceof ScrollEvent) {
			se = (ScrollEvent)e;
			if (e.getEventType() == ScrollEvent.SCROLL) {
				cn.onScroll(se);
			}
		} else if (e instanceof KeyEvent) {
			ke = (KeyEvent)e;
			if (e.getEventType() == KeyEvent.KEY_PRESSED) {
				cn.onKeyPressed(ke);
			} else if (e.getEventType() == KeyEvent.KEY_RELEASED) {
				cn.onKeyReleased(ke);
			} else if (e.getEventType() == KeyEvent.KEY_TYPED) {
				cn.onKeyTyped(ke);
			}
		}
	}
}
