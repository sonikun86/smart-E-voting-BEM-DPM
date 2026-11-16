class Voter {
  final String nim;
  final String name;
  final String studyProgram;
  final String faculty;
  final String token;
  bool hasVoted;
  DateTime? votedAt;
  String? receiptCode;

  Voter({
    required this.nim,
    required this.name,
    required this.studyProgram,
    required this.faculty,
    required this.token,
    this.hasVoted = false,
    this.votedAt,
    this.receiptCode,
  });
}
