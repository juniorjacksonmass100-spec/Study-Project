import SwiftUI

private struct UniversityCatalogItem: Identifiable {
    var id: String { code }
    let code: String
    let fullName: String
    let courseCount: Int
    let streamCount: Int
}

private struct CourseCatalogItem: Identifiable {
    var id: String { code }
    let code: String
    let name: String
    let years: [Int]
    let streamCount: Int
}

struct CascadingProgramSelectorView: View {
    let programs: [ProgramInfo]
    @Binding var selection: ProgramSelection
    let palette: TimeThemePalette
    var requireExplicitUniversity: Bool = false
    var isEnabled: Bool = true

    @State private var showUniversitySheet = false
    @State private var showCourseSheet = false

    private let preferredUniOrder = ["IFM", "DIT", "DMI", "SFUCHAS", "NIT", "UDOM"]

    private var universities: [String] {
        let unique = Array(Set(programs.map { $0.university }))
        if unique.isEmpty { return ["IFM"] }
        return unique.sorted { a, b in
            let ia = preferredUniOrder.firstIndex(of: a.uppercased()) ?? 99
            let ib = preferredUniOrder.firstIndex(of: b.uppercased()) ?? 99
            if ia != ib { return ia < ib }
            return a < b
        }
    }

    private var universityItems: [UniversityCatalogItem] {
        universities.map { code in
            let matches = programs.filter { $0.university == code }
            return UniversityCatalogItem(
                code: code,
                fullName: BundledCatalogLoader.universityFullName(for: code),
                courseCount: Set(matches.map { $0.course }).count,
                streamCount: matches.count
            )
        }
    }

    private var hasChosenUniversity: Bool {
        !requireExplicitUniversity || (!selection.university.isEmpty && universities.contains(selection.university))
    }

    private var effectiveUni: String {
        if universities.contains(selection.university) { return selection.university }
        return hasChosenUniversity ? (universities.first ?? "IFM") : ""
    }

    private var campuses: [String] {
        guard !effectiveUni.isEmpty else { return [] }
        let list = Array(Set(programs.filter { $0.university == effectiveUni }.map { $0.campus })).sorted()
        return list.isEmpty ? ["Main Campus"] : list
    }

    private var effectiveCampus: String {
        campuses.contains(selection.campus) ? selection.campus : (campuses.first ?? "")
    }

    private var courseCatalog: [CourseCatalogItem] {
        guard !effectiveUni.isEmpty else { return [] }
        let filtered = programs.filter { $0.university == effectiveUni && $0.campus == effectiveCampus }
        let grouped = Dictionary(grouping: filtered) { $0.course }
        return grouped.map { code, items in
            CourseCatalogItem(
                code: code,
                name: items.first?.courseName ?? code,
                years: Array(Set(items.map { $0.yearLevel })).sorted(),
                streamCount: items.count
            )
        }.sorted { $0.code < $1.code }
    }

    private var effectiveCourse: String {
        guard hasChosenUniversity else { return "" }
        if courseCatalog.contains(where: { $0.code == selection.course }) {
            return selection.course
        }
        return courseCatalog.first?.code ?? selection.course
    }

    private var effectiveCourseName: String {
        courseCatalog.first(where: { $0.code == effectiveCourse })?.name ?? effectiveCourse
    }

    private var years: [Int] {
        guard !effectiveUni.isEmpty, !effectiveCourse.isEmpty else { return [] }
        let yrs = Set(programs.filter {
            $0.university == effectiveUni && $0.campus == effectiveCampus && $0.course == effectiveCourse
        }.map { $0.yearLevel }).sorted()
        return yrs.isEmpty ? [1] : yrs
    }

    private var effectiveYear: Int {
        guard !years.isEmpty else { return 1 }
        return years.contains(selection.yearLevel) ? selection.yearLevel : (years.first ?? 1)
    }

    private var matchingPrograms: [ProgramInfo] {
        guard !effectiveUni.isEmpty, !effectiveCourse.isEmpty else { return [] }
        return programs.filter {
            $0.university == effectiveUni &&
            $0.campus == effectiveCampus &&
            $0.course == effectiveCourse &&
            $0.yearLevel == effectiveYear
        }.sorted { $0.stream < $1.stream }
    }

    private var selectedProgram: ProgramInfo? {
        matchingPrograms.first(where: { $0.stream == selection.stream }) ?? matchingPrograms.first
    }

    private var effectiveStream: String {
        hasChosenUniversity ? (selectedProgram?.stream ?? selection.stream) : ""
    }

    private var availableGroups: [String] {
        selectedProgram?.normalizedGroups ?? ["ALL"]
    }

    private var effectiveGroup: String {
        guard hasChosenUniversity else { return "" }
        return availableGroups.contains(selection.groupName) ? selection.groupName : (availableGroups.first ?? "ALL")
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            // 1. University card
            Button {
                showUniversitySheet = true
            } label: {
                HStack(spacing: 12) {
                    Image(systemName: "building.columns.fill")
                        .font(.system(size: 18))
                        .foregroundColor(palette.primary)
                        .frame(width: 40, height: 40)
                        .background(palette.primary.opacity(0.14))
                        .clipShape(RoundedRectangle(cornerRadius: 12))

                    VStack(alignment: .leading, spacing: 2) {
                        Text(hasChosenUniversity ? "Selected University (\(effectiveUni))" : "University / Institute (\(universities.count) available)")
                            .font(.caption2.weight(.semibold))
                            .foregroundColor(hasChosenUniversity ? palette.textSecondary : palette.primary)
                        Text(hasChosenUniversity ? BundledCatalogLoader.universityFullName(for: effectiveUni) : "Choose Your University")
                            .font(.subheadline.weight(.bold))
                            .foregroundColor(palette.textPrimary)
                            .lineLimit(1)
                        Text(hasChosenUniversity ? "\(effectiveCampus) • \(courseCatalog.count) \(courseCatalog.count == 1 ? "course" : "courses")" : "Tap to view all supported universities")
                            .font(.caption2)
                            .foregroundColor(palette.textSecondary)
                            .lineLimit(1)
                    }
                    Spacer()
                    Image(systemName: "chevron.down.circle.fill")
                        .foregroundColor(palette.primary)
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 12)
                .background(hasChosenUniversity ? palette.surfaceVariant.opacity(0.65) : palette.primaryContainer.opacity(0.5))
                .overlay(
                    RoundedRectangle(cornerRadius: 16)
                        .stroke(hasChosenUniversity ? palette.cardBorder : palette.primary.opacity(0.65), lineWidth: hasChosenUniversity ? 1 : 1.5)
                )
                .clipShape(RoundedRectangle(cornerRadius: 16))
            }
            .buttonStyle(.plain)
            .disabled(!isEnabled || universities.isEmpty)
            .accessibilityIdentifier("selector_university")

            if hasChosenUniversity {
                if campuses.count > 1 {
                    HStack {
                        Label("Campus: \(effectiveCampus)", systemImage: "mappin.and.ellipse")
                            .font(.caption.weight(.medium))
                            .foregroundColor(palette.textSecondary)
                        Spacer()
                        Menu {
                            ForEach(campuses, id: \.self) { campus in
                                Button(campus) { selectHierarchy(campus: campus) }
                            }
                        } label: {
                            Text("Change")
                                .font(.caption.weight(.bold))
                                .foregroundColor(palette.primary)
                        }
                    }
                    .padding(.horizontal, 4)
                }

                // 2. Course Catalogue Card
                Button {
                    showCourseSheet = true
                } label: {
                    let displayTitle = (effectiveCourseName.isEmpty || effectiveCourseName.caseInsensitiveCompare(effectiveCourse) == .orderedSame)
                        ? effectiveCourse
                        : "\(effectiveCourse) — \(effectiveCourseName)"

                    HStack(spacing: 10) {
                        Image(systemName: "graduationcap.fill")
                            .foregroundColor(palette.primary)
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Course / Degree Programme (\(courseCatalog.count) available)")
                                .font(.caption2.weight(.medium))
                                .foregroundColor(palette.textSecondary)
                            Text(displayTitle)
                                .font(.subheadline.weight(.semibold))
                                .foregroundColor(palette.textPrimary)
                                .lineLimit(1)
                        }
                        Spacer()
                        Image(systemName: "chevron.down")
                            .font(.caption.weight(.bold))
                            .foregroundColor(palette.textSecondary)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 11)
                    .background(palette.surfaceVariant.opacity(0.65))
                    .overlay(
                        RoundedRectangle(cornerRadius: 14)
                            .stroke(palette.cardBorder, lineWidth: 1)
                    )
                    .clipShape(RoundedRectangle(cornerRadius: 14))
                }
                .buttonStyle(.plain)
                .disabled(!isEnabled || courseCatalog.isEmpty)
                .accessibilityIdentifier("selector_course")

                // 3. Year of Study
                VStack(alignment: .leading, spacing: 6) {
                    Text("Year of Study")
                        .font(.caption.weight(.semibold))
                        .foregroundColor(palette.textSecondary)
                    HStack(spacing: 8) {
                        ForEach(years, id: \.self) { yr in
                            let selected = yr == effectiveYear
                            Button {
                                if isEnabled { selectHierarchy(year: yr) }
                            } label: {
                                Text("Year \(yr)")
                                    .font(.caption.weight(selected ? .bold : .medium))
                                    .frame(maxWidth: .infinity, minHeight: 42)
                                    .background(selected ? palette.primary : palette.surfaceVariant.opacity(0.6))
                                    .foregroundColor(selected ? .white : palette.textPrimary)
                                    .clipShape(RoundedRectangle(cornerRadius: 12))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }

                // 4. Stream / Track
                if matchingPrograms.count > 1 || (matchingPrograms.count == 1 && matchingPrograms.first?.streamLabel != "All Students") {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Stream / Track")
                            .font(.caption.weight(.semibold))
                            .foregroundColor(palette.textSecondary)
                        LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)], spacing: 8) {
                            ForEach(matchingPrograms) { prog in
                                let selected = prog.stream == effectiveStream
                                let label: String = {
                                    if prog.streamLabel.hasPrefix("Track:") {
                                        return prog.streamLabel.replacingOccurrences(of: "Track:", with: "").trimmingCharacters(in: .whitespaces)
                                    } else if prog.university == "DIT" && prog.streamLabel.hasPrefix("Stream ") {
                                        return prog.streamLabel
                                    } else {
                                        return prog.stream
                                    }
                                }()
                                Button {
                                    if isEnabled { selectHierarchy(stream: prog.stream) }
                                } label: {
                                    Text(label)
                                        .font(.caption.weight(selected ? .bold : .medium))
                                        .lineLimit(1)
                                        .frame(maxWidth: .infinity, minHeight: 42)
                                        .padding(.horizontal, 6)
                                        .background(selected ? palette.primary : palette.surfaceVariant.opacity(0.6))
                                        .foregroundColor(selected ? .white : palette.textPrimary)
                                        .clipShape(RoundedRectangle(cornerRadius: 12))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                }

                // 5. Tutorial / Practical Group
                VStack(alignment: .leading, spacing: 6) {
                    Text(effectiveUni == "NIT" && availableGroups.count > 1 ? "Practical Session Group" : "Tutorial Group")
                        .font(.caption.weight(.semibold))
                        .foregroundColor(palette.textSecondary)

                    if availableGroups == ["ALL"] {
                        Text("All Lectures & Sessions Included (\(effectiveStream))")
                            .font(.caption.weight(.medium))
                            .foregroundColor(palette.textPrimary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 10)
                            .background(palette.surfaceVariant.opacity(0.55))
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    } else {
                        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 6), count: 4), spacing: 6) {
                            ForEach(availableGroups, id: \.self) { group in
                                let selected = group == effectiveGroup
                                let label = group == "ALL" ? "All" : group
                                Button {
                                    if isEnabled { selectHierarchy(group: group) }
                                } label: {
                                    Text(label)
                                        .font(.caption.weight(selected ? .bold : .medium))
                                        .frame(maxWidth: .infinity, minHeight: 42)
                                        .background(selected ? palette.primary : palette.surfaceVariant.opacity(0.6))
                                        .foregroundColor(selected ? .white : palette.textPrimary)
                                        .clipShape(RoundedRectangle(cornerRadius: 12))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                }
            }
        }
        .sheet(isPresented: $showUniversitySheet) {
            UniversityPickerSheet(
                items: universityItems,
                selectedCode: effectiveUni,
                palette: palette
            ) { chosen in
                showUniversitySheet = false
                selectHierarchy(uni: chosen)
            }
        }
        .sheet(isPresented: $showCourseSheet) {
            CoursePickerSheet(
                university: effectiveUni,
                campus: effectiveCampus,
                courses: courseCatalog,
                selectedCode: effectiveCourse,
                palette: palette
            ) { chosen in
                showCourseSheet = false
                selectHierarchy(course: chosen)
            }
        }
    }

    private func selectHierarchy(
        uni: String? = nil,
        campus: String? = nil,
        course: String? = nil,
        year: Int? = nil,
        stream: String? = nil,
        group: String? = nil
    ) {
        let targetUni = uni ?? effectiveUni
        let nextCampuses = Array(Set(programs.filter { $0.university == targetUni }.map { $0.campus })).sorted()
        let reqCampus = campus ?? effectiveCampus
        let finalCampus = nextCampuses.contains(reqCampus) ? reqCampus : (nextCampuses.first ?? "Main Campus")

        let nextCourses = Array(Set(programs.filter { $0.university == targetUni && $0.campus == finalCampus }.map { $0.course })).sorted()
        let reqCourse = course ?? effectiveCourse
        let finalCourse = nextCourses.contains(reqCourse) ? reqCourse : (nextCourses.first ?? reqCourse)

        let nextYears = Set(programs.filter {
            $0.university == targetUni && $0.campus == finalCampus && $0.course == finalCourse
        }.map { $0.yearLevel }).sorted()
        let reqYear = year ?? effectiveYear
        let finalYear = nextYears.contains(reqYear) ? reqYear : (nextYears.first ?? 1)

        let nextProgs = programs.filter {
            $0.university == targetUni && $0.campus == finalCampus && $0.course == finalCourse && $0.yearLevel == finalYear
        }.sorted { $0.stream < $1.stream }
        let reqStream = stream ?? effectiveStream
        let finalProg = nextProgs.first(where: { $0.stream == reqStream }) ?? nextProgs.first
        let finalStream = finalProg?.stream ?? reqStream

        let nextGroups = finalProg?.normalizedGroups ?? ["ALL"]
        let reqGroup = group ?? effectiveGroup
        let finalGroup = nextGroups.contains(reqGroup) ? reqGroup : (nextGroups.first ?? "ALL")

        selection = ProgramSelection(
            university: targetUni,
            campus: finalCampus,
            course: finalCourse,
            yearLevel: finalYear,
            stream: finalStream,
            groupName: finalGroup
        )
    }
}

private struct UniversityPickerSheet: View {
    let items: [UniversityCatalogItem]
    let selectedCode: String
    let palette: TimeThemePalette
    let onSelect: (String) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var query = ""

    private var filtered: [UniversityCatalogItem] {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard !q.isEmpty else { return items }
        return items.filter { $0.code.lowercased().contains(q) || $0.fullName.lowercased().contains(q) }
    }

    var body: some View {
        NavigationStack {
            List(filtered) { item in
                Button {
                    onSelect(item.code)
                } label: {
                    HStack(spacing: 12) {
                        Text(item.code)
                            .font(.caption.weight(.bold))
                            .foregroundColor(palette.primary)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .background(palette.primary.opacity(0.14))
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                        VStack(alignment: .leading, spacing: 2) {
                            Text(item.fullName)
                                .font(.subheadline.weight(.semibold))
                                .foregroundColor(palette.textPrimary)
                            Text("\(item.courseCount) courses • \(item.streamCount) streams")
                                .font(.caption2)
                                .foregroundColor(palette.textSecondary)
                        }
                        Spacer()
                        if item.code == selectedCode {
                            Image(systemName: "checkmark.circle.fill")
                                .foregroundColor(palette.primary)
                        }
                    }
                    .padding(.vertical, 4)
                }
            }
            .searchable(text: $query, prompt: "Search university name or code")
            .navigationTitle("Choose Your University")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") { dismiss() }
                }
            }
        }
    }
}

private struct CoursePickerSheet: View {
    let university: String
    let campus: String
    let courses: [CourseCatalogItem]
    let selectedCode: String
    let palette: TimeThemePalette
    let onSelect: (String) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var query = ""

    private var filtered: [CourseCatalogItem] {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard !q.isEmpty else { return courses }
        return courses.filter { $0.code.lowercased().contains(q) || $0.name.lowercased().contains(q) }
    }

    var body: some View {
        NavigationStack {
            List(filtered) { item in
                let yrsLabel = item.years.count == 1
                    ? "Year \(item.years.first ?? 1)"
                    : "Years \(item.years.first ?? 1)–\(item.years.last ?? 1)"
                Button {
                    onSelect(item.code)
                } label: {
                    HStack(spacing: 12) {
                        Text(item.code)
                            .font(.caption.weight(.bold))
                            .foregroundColor(palette.primary)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .background(palette.primary.opacity(0.14))
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                        VStack(alignment: .leading, spacing: 2) {
                            Text(item.name.isEmpty ? "Programme \(item.code)" : item.name)
                                .font(.subheadline.weight(.semibold))
                                .foregroundColor(palette.textPrimary)
                            Text("\(yrsLabel) • \(item.streamCount) \(item.streamCount == 1 ? "stream" : "streams")")
                                .font(.caption2)
                                .foregroundColor(palette.textSecondary)
                        }
                        Spacer()
                        if item.code == selectedCode {
                            Image(systemName: "checkmark.circle.fill")
                                .foregroundColor(palette.primary)
                        }
                    }
                    .padding(.vertical, 4)
                }
            }
            .searchable(text: $query, prompt: "Search course code or title")
            .navigationTitle("\(university) Courses")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Close") { dismiss() }
                }
            }
        }
    }
}
