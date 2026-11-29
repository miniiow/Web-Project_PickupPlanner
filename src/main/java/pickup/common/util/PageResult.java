package pickup.common.util;

import java.util.List;

/** 한 쪽 분량의 목록과 쪽 정보 */
public class PageResult<T> {

	private final List<T> items;
	private final int page;
	private final int size;
	private final int total;

	public PageResult(List<T> items, int page, int size, int total) {
		this.items = items;
		this.page = page;
		this.size = size;
		this.total = total;
	}

	public List<T> getItems() {
		return items;
	}

	public int getPage() {
		return page;
	}

	public int getSize() {
		return size;
	}

	public int getTotal() {
		return total;
	}

	public int getTotalPages() {
		return total == 0 ? 1 : (total + size - 1) / size;
	}

	public boolean isHasPrev() {
		return page > 1;
	}

	public boolean isHasNext() {
		return page < getTotalPages();
	}
}
