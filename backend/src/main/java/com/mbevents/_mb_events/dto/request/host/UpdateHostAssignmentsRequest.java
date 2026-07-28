package com.mbevents._mb_events.dto.request.host;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class UpdateHostAssignmentsRequest {

  private List<String> eventIds = new ArrayList<>();
}
