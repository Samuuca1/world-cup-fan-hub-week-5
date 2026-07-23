package com.cpan228.World.Cup.Event.Hub.controllers;

import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.cpan228.World.Cup.Event.Hub.model.Match;
import com.cpan228.World.Cup.Event.Hub.model.WatchEvent;
import com.cpan228.World.Cup.Event.Hub.service.MatchService;
import com.cpan228.World.Cup.Event.Hub.service.WatchEventService;

import jakarta.validation.Valid;

@Controller
public class WatchEventController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "title",
            "venue",
            "capacity",
            "eventTime"
    );

    private static final Set<String> ALLOWED_FILTER_TYPES = Set.of(
            "all",
            "title",
            "capacity",
            "largest",
            "venueCapacity"
    );

    private static final int VENUE_MINIMUM_CAPACITY = 10;

    private final WatchEventService watchEventService;
    private final MatchService matchService;

    public WatchEventController(
            WatchEventService watchEventService,
            MatchService matchService
    ) {
        this.watchEventService = watchEventService;
        this.matchService = matchService;
    }

    @GetMapping("/create-event")
    public String displayCreateEvent(Model model) {

        WatchEvent watchEvent = new WatchEvent();
        watchEvent.setMatch(new Match());

        model.addAttribute("watchEvent", watchEvent);
        model.addAttribute("matches", matchService.getMatchList());

        return "create-event";
    }

    @PostMapping("/create-event")
    public String createEvent(
            @Valid @ModelAttribute("watchEvent") WatchEvent watchEvent,
            BindingResult bindingResult,
            Model model
    ) {

        if (bindingResult.hasErrors()) {
            model.addAttribute(
                    "matches",
                    matchService.getMatchList()
            );

            return "create-event";
        }

        if (watchEvent.getMatch() != null
                && watchEvent.getMatch().getId() != null) {

            Match match = matchService.getMatchById(
                    watchEvent.getMatch().getId()
            );

            watchEvent.setMatch(match);
        }

        watchEventService.addWatchEvent(watchEvent);

        return "redirect:/events";
    }

    @GetMapping("/events")
    public String displayEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "ASC") String direction,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "all") String filterType,
            Model model
    ) {

        // Prevent negative pages.
        page = Math.max(page, 0);

        // Use 5 when an invalid page size is entered.
        size = size > 0 ? size : 5;

        // Only allow properties that exist inside WatchEvent.
        sort = ALLOWED_SORT_FIELDS.contains(sort)
                ? sort
                : "id";

        // Only allow the filter choices from events.html.
        filterType = ALLOWED_FILTER_TYPES.contains(filterType)
                ? filterType
                : "all";

        Sort.Direction sortDirection = Sort.Direction
                .fromOptionalString(direction)
                .orElse(Sort.Direction.ASC);

        direction = sortDirection.name();

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sort)
        );

        String cleanSearch = search == null
                ? ""
                : search.trim();

        Page<WatchEvent> eventPage;

        if ("title".equalsIgnoreCase(filterType)
                && !cleanSearch.isEmpty()) {

            eventPage = watchEventService.searchByTitle(
                    cleanSearch,
                    pageable
            );

        } else if ("capacity".equalsIgnoreCase(filterType)) {

            int capacity = 0;

            try {
                capacity = Integer.parseInt(cleanSearch);
            } catch (NumberFormatException ignored) {
                // The assignment asks us to use 0
                // when the entered value is invalid.
            }

            eventPage
                    = watchEventService.searchByCapacityGreaterThan(
                            capacity,
                            pageable
                    );

        } else if ("largest".equalsIgnoreCase(filterType)) {

            eventPage
                    = watchEventService.searchLargestEvents(pageable);

        } else if ("venueCapacity".equalsIgnoreCase(filterType)
                && !cleanSearch.isEmpty()) {

            eventPage
                    = watchEventService.searchByVenueAndCapacity(
                            cleanSearch,
                            VENUE_MINIMUM_CAPACITY,
                            pageable
                    );

        } else {

            eventPage
                    = watchEventService.getWatchEvents(pageable);
        }

        // Information used to display the current page.
        model.addAttribute(
                "events",
                eventPage.getContent()
        );

        model.addAttribute(
                "totalPages",
                eventPage.getTotalPages()
        );

        model.addAttribute(
                "totalElements",
                eventPage.getTotalElements()
        );

        model.addAttribute(
                "currentPage",
                eventPage.getNumber()
        );

        model.addAttribute(
                "pageSize",
                eventPage.getSize()
        );

        model.addAttribute(
                "hasPrevious",
                eventPage.hasPrevious()
        );

        model.addAttribute(
                "hasNext",
                eventPage.hasNext()
        );

        // Return the selected search, filtering,
        // and sorting options to events.html.
        model.addAttribute("search", cleanSearch);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        model.addAttribute("filterType", filterType);

        return "events";
    }
}
