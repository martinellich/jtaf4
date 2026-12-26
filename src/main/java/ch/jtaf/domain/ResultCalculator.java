package ch.jtaf.domain;

import ch.jtaf.db.tables.records.EventRecord;
import org.springframework.stereotype.Service;

@Service
public class ResultCalculator {

	public int calculatePoints(EventRecord event, String result) {
		double points = switch (EventType.valueOf(event.getEventType())) {
			case RUN -> event.getA() * Math.pow((event.getB() - Double.parseDouble(result) * 100) / 100, event.getC());
			case RUN_LONG -> {
				@SuppressWarnings("StringSplitter")
				String[] parts = result.split("\\.");
				double time;
				if (parts.length == 1) {
					time = Double.parseDouble(parts[0]) * 60;
				}
				else {
					time = Double.parseDouble(parts[0]) * 60 + Double.parseDouble(parts[1]);
				}
				yield event.getA() * Math.pow((event.getB() - time * 100) / 100, event.getC());
			}
			case JUMP_THROW ->
				event.getA() * Math.pow((Double.parseDouble(result) * 100 - event.getB()) / 100, event.getC());
		};
		// BR-055: results below the event threshold produce NaN or negative values
		if (Double.isNaN(points) || points < 0) {
			return 0;
		}
		return (int) Math.round(points);
	}

}
