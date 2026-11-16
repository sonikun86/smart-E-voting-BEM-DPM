enum CandidateCategory { bem, dpm }

class Candidate {
  final String id;
  final int ballotNumber;
  final CandidateCategory category;
  final String leaderName;
  final String? viceLeaderName;
  final String faculty;
  final String slogan;
  final String vision;
  final List<String> missions;
  final List<String> workPrograms;
  int voteCount;

  Candidate({
    required this.id,
    required this.ballotNumber,
    required this.category,
    required this.leaderName,
    this.viceLeaderName,
    required this.faculty,
    required this.slogan,
    required this.vision,
    required this.missions,
    required this.workPrograms,
    this.voteCount = 0,
  });

  String get displayName {
    if (viceLeaderName != null && viceLeaderName!.isNotEmpty) {
      return '$leaderName & $viceLeaderName';
    }
    return leaderName;
  }

  String get categoryLabel {
    switch (category) {
      case CandidateCategory.bem:
        return 'Presiden & Wapres BEM';
      case CandidateCategory.dpm:
        return 'Anggota DPM Universitas';
    }
  }
}
