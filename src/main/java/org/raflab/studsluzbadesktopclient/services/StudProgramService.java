package org.raflab.studsluzbadesktopclient.services;

import lombok.AllArgsConstructor;
import org.raflab.studsluzba.model.dtos.StudijskiProgramDTO;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

@Service
@AllArgsConstructor
public class StudProgramService {

	private final RestTemplate restTemplate;
	private final String baseUrl;

	private static final String STUDPROGRAMI_URL_PATH = "/api/studprogram";

	private String url(String suffix) {
		return baseUrl + STUDPROGRAMI_URL_PATH + suffix;
	}

	public List<StudijskiProgramDTO> getSudijskiProgramiSorted() {
		try {
			// očekivano: /api/studprogram/all/sorted
			StudijskiProgramDTO[] retVal =
					restTemplate.getForObject(url("/all/sorted"), StudijskiProgramDTO[].class);

			if (retVal == null || retVal.length == 0) return fallbackPrograms();
			return Arrays.asList(retVal);
		} catch (Exception ex) {
			// fallback kad API pukne / vrati prazno
			return fallbackPrograms();
		}
	}

	private static List<StudijskiProgramDTO> fallbackPrograms() {
		StudijskiProgramDTO rn = new StudijskiProgramDTO();
		rn.setId(2L);
		rn.setOznaka("RN");
		rn.setNaziv("Računarske nauke");

		StudijskiProgramDTO si = new StudijskiProgramDTO();
		si.setId(4L);
		si.setOznaka("SI");
		si.setNaziv("Softversko inženjerstvo");


		StudijskiProgramDTO st = new StudijskiProgramDTO();
		si.setId(5L);
		si.setOznaka("SI");
		si.setNaziv("Tesitranje softver");

		return List.of(rn, si);
	}
}
