package mod.pbj.compat.firstperson;

import java.lang.reflect.Field;

final class FirstPersonModelCompatImpl extends FirstPersonModelCompat {
	private final Field isRenderingPlayerField;

	FirstPersonModelCompatImpl() throws ClassNotFoundException, NoSuchFieldException {
		Class<?> coreClass = Class.forName("dev.tr7zw.firstperson.FirstPersonModelCore");
		this.isRenderingPlayerField = coreClass.getDeclaredField("isRenderingPlayer");
		this.isRenderingPlayerField.setAccessible(true);
	}

	@Override
	public boolean isRenderingFirstPersonBody() {
		try {
			Object value = this.isRenderingPlayerField.get(null);
			return value instanceof Boolean bool ? bool : false;
		} catch (IllegalAccessException e) {
			return false;
		}
	}
}
